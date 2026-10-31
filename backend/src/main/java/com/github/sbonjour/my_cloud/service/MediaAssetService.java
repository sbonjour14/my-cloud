package com.github.sbonjour.my_cloud.service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.KeysetScrollPosition;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Window;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.github.sbonjour.my_cloud.FileType;
import com.github.sbonjour.my_cloud.MediaAssetWindow;
import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.MediaAsset;
import com.github.sbonjour.my_cloud.entity.MediaAsset.MediaAssetBuilder;
import com.github.sbonjour.my_cloud.entity.StoredFile;
import com.github.sbonjour.my_cloud.entity.User;
import com.github.sbonjour.my_cloud.exception.InvalidInputException;
import com.github.sbonjour.my_cloud.exception.NotFoundException;
import com.github.sbonjour.my_cloud.filter.MediaAssetFilter;
import com.github.sbonjour.my_cloud.repository.MediaAssetRepository;
import com.github.sbonjour.my_cloud.specification.MediaAssetSpecs;
import com.github.sbonjour.my_cloud.util.TransactionUtils;

import lombok.RequiredArgsConstructor;

/**
 * Service managing media assets (photos and videos) owned by users.
 * A media asset can be in several albums, but only once in each one.
 * Several media assets can share the same stored file.
 */
@Service
@RequiredArgsConstructor
public class MediaAssetService {

    private final MediaAssetRepository mediaAssetRepository;
    private final StoredFileService storedFileService;
    private final AlbumService albumService;
    private final AlbumItemService albumItemService;
    private final ThumbnailService thumbnailService;
    private final FileService fileService;

    @Value("${file.storage.path:/app/uploads}")
    private String uploadPath;

    /**
     * Creates a media asset for an existing stored file, adds it to an album and
     * requests the generation of its thumbnail (asynchronous).
     * If {@code taken_at} is null, the creation date is used for sorting.
     *
     * @param owner    the owner of the media asset
     * @param filename the original name of the file
     * @param sf       the stored file
     * @param taken_at the date the media was taken, may be null
     * @param album    the album to add the media asset to
     * @return the created media asset
     */
    @Transactional
    public MediaAsset createMediaAsset(User owner, String filename, StoredFile sf, Instant taken_at, Album album) {
        MediaAssetBuilder builder = MediaAsset.builder();

        builder.owner(owner)
                .filename(filename)
                .storedFile(sf)
                .fileType(sf.getFileType())
                .takenAt(taken_at);

        MediaAsset ma = mediaAssetRepository.save(builder.build());

        albumItemService.addMediaAssetInAlbum(album, ma);

        thumbnailService.generateThumbnail(ma);

        return ma;
    }

    /**
     * Finds a media asset by its id.
     *
     * @param id the id of the media asset
     * @return the media asset
     * @throws NotFoundException if it does not exist
     */
    public MediaAsset getById(UUID id) {
        MediaAsset mediaAsset = mediaAssetRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Media asset not found"));
        return mediaAsset;
    }

    /**
     * Finds a media asset by its id, restricted to its owner.
     *
     * @param id   the id of the media asset
     * @param user the owner
     * @return the media asset
     * @throws NotFoundException if it does not exist or does not belong to the user
     */
    public MediaAsset getByIdAndUser(UUID id, User user) {
        MediaAsset mediaAsset = mediaAssetRepository.findByIdAndOwner(id, user)
                .orElseThrow(() -> new NotFoundException("Media asset not found"));
        return mediaAsset;
    }

    /**
     * Removes a media asset from an album.
     * The media asset is only deleted if it is no longer in any album. In that
     * case,
     * the stored file and the physical file are deleted too, unless another media
     * asset
     * still uses them. The physical file is deleted after the transaction commits.
     *
     * @param id      the id of the media asset
     * @param user    the owner
     * @param albumId the id of the album, or null for the root album
     * @throws NotFoundException if the media asset or the album is not found
     */
    @Transactional
    public void deleteMediaAssetFromAlbum(UUID id, User user, UUID albumId) {
        MediaAsset mediaAsset = getByIdAndUser(id, user);

        Album a = albumService.getAlbum(albumId, user);

        albumItemService.deleteMediaAssetFromAlbum(mediaAsset, a);

        if (albumItemService.existsByMediaAssetId(id))
            return;
        StoredFile storedFile = mediaAsset.getStoredFile();
        mediaAssetRepository.delete(mediaAsset);

        List<MediaAsset> remaining = mediaAssetRepository.findByStoredFile(storedFile);

        if (remaining.isEmpty()) {
            TransactionUtils.runAfterCommit(() -> {
                fileService.deleteFile(storedFile.getStoragePath());
                if (storedFile.isHasThumbnail())
                    fileService.deleteFile(storedFile.getThumbnailPath());
            });
            storedFileService.delete(storedFile);
        }
    }

    /**
     * Computes the storage used by a user.
     *
     * @param user the user
     * @return the total size in bytes
     */
    public Long getStorageUsed(User user) {
        return mediaAssetRepository.getUserStorageUsed(user);
    }

    /**
     * Finds the media asset of a user for a given stored file.
     *
     * @param owner the owner
     * @param sf    the stored file
     * @return the media asset, or null if none exists
     */
    public MediaAsset getByOwnerAndStoredFile(User owner, StoredFile sf) {
        return mediaAssetRepository.findByOwnerAndStoredFile(owner, sf).orElse(null);
    }

    /**
     * Marks the thumbnail of a media asset as ready.
     * Called by the thumbnail worker once the thumbnail has been generated.
     *
     * @param id the id of the media asset
     * @throws NotFoundException if the media asset does not exist
     */
    public void markThumbnailReady(UUID id) {
        MediaAsset ma = getById(id);
        StoredFile sf = ma.getStoredFile();
        sf.setHasThumbnail(true);
        storedFileService.save(sf);
    }

    /**
     * Counts the media assets of a user.
     *
     * @param user the owner
     * @return the number of media assets
     */
    public long countByOwner(User user) {
        return mediaAssetRepository.countByOwner(user);
    }

    /**
     * Decodes a pagination cursor (Base64 of {@code sortDate|id}).
     *
     * @param cursor the cursor, may be null or blank for the first page
     * @return the scroll position
     * @throws InvalidInputException if the cursor is malformed
     */
    private ScrollPosition decodeCursor(String cursor) {
        if (cursor == null || cursor.isBlank())
            return ScrollPosition.keyset();
        try {
            String raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            String[] parts = raw.split("\\|");
            Map<String, Object> keys = new LinkedHashMap<>();
            keys.put("sortDate", Instant.parse(parts[0]));
            keys.put("id", UUID.fromString(parts[1]));
            return ScrollPosition.forward(keys);
        } catch (RuntimeException e) {
            throw new InvalidInputException("Curseur invalide");
        }
    }

    /**
     * Encodes a scroll position as a pagination cursor.
     *
     * @param pos the scroll position
     * @return the cursor
     */
    private String encodeCursor(KeysetScrollPosition pos) {
        Map<String, Object> keys = pos.getKeys();
        String raw = keys.get("sortDate") + "|" + keys.get("id");
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Retrieves a page of media assets, sorted by sort date then id.
     * Only the media assets directly in the album are returned, not those of its
     * sub-albums. If {@code albumId} is null, the root album is used.
     *
     * @param cursor  the cursor of the page, null for the first page
     * @param size    the number of items per page
     * @param asc     true for ascending order, false for descending
     * @param user    the owner
     * @param type    the file type filter, may be null
     * @param albumId the id of the album, or null for the root album
     * @return the media assets and the cursor of the next page (null if none)
     * @throws NotFoundException     if the album does not exist
     * @throws InvalidInputException if the cursor is malformed
     */
    public MediaAssetWindow getScroll(String cursor, int size, boolean asc, User user, FileType type, UUID albumId) {
        MediaAssetFilter filter;
        if (albumId == null)
            filter = new MediaAssetFilter(user, type, albumService.getRootAlbum(user).getId());
        else {
            albumService.checkAlbumValid(albumId, user);
            filter = new MediaAssetFilter(user, type, albumId);
        }

        Sort sort = asc
                ? Sort.by("sortDate", "id").ascending()
                : Sort.by("sortDate", "id").descending();

        ScrollPosition position = decodeCursor(cursor);

        Specification<MediaAsset> specs = MediaAssetSpecs.fromFilter(filter);

        Window<MediaAsset> window = mediaAssetRepository.findBy(specs, q -> q
                .sortBy(sort)
                .limit(size)
                .scroll(position));

        String next = (window.hasNext() && !window.isEmpty())
                ? encodeCursor((KeysetScrollPosition) window.positionAt(window.size() - 1))
                : null;

        return new MediaAssetWindow(window.getContent(), next);
    }

    /**
     * Lists the media assets directly in an album.
     *
     * @param a     the album
     * @param owner the owner
     * @return the media assets of the album
     */
    public List<MediaAsset> getFromAlbum(Album a, User owner) {
        MediaAssetFilter filter = new MediaAssetFilter(owner, null, a.getId());
        Specification<MediaAsset> spec = MediaAssetSpecs.fromFilter(filter);

        return mediaAssetRepository.findAll(spec);
    }

    /**
     * Deletes the given media assets that are no longer in any album.
     * Stored files are not deleted here, they are cleaned up by
     * {@code OrphanedFileCleanupJob}.
     *
     * @param assetIds the ids of the media assets to check
     */
    public void deleteOrphans(List<UUID> assetIds) {
        if (assetIds.isEmpty())
            return;
        List<UUID> orphans = assetIds.stream()
                .filter(id -> !albumItemService.existsByMediaAssetId(id))
                .toList();
        mediaAssetRepository.deleteAllById(orphans);
    }
}
