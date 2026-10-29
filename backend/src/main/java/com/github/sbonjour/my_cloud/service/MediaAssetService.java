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
import com.github.sbonjour.my_cloud.exception.NotFoundException;
import com.github.sbonjour.my_cloud.filter.MediaAssetFilter;
import com.github.sbonjour.my_cloud.repository.MediaAssetRepository;
import com.github.sbonjour.my_cloud.specification.MediaAssetSpecs;
import com.github.sbonjour.my_cloud.util.TransactionUtils;

import lombok.RequiredArgsConstructor;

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


    @Transactional 
    public MediaAsset createMediaAsset(User owner, String filename, StoredFile sf, Instant taken_at, UUID parentId) {
        Album album = albumService.getAlbum(parentId, owner);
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


    public MediaAsset getById(UUID id) {
        MediaAsset mediaAsset = mediaAssetRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Media asset not found"));
        return mediaAsset;
    }

    public MediaAsset getByIdAndUser(UUID id, User user) {
        MediaAsset mediaAsset = mediaAssetRepository.findByIdAndOwner(id, user)
                .orElseThrow(() -> new NotFoundException("Media asset not found"));
        return mediaAsset;
    }

    @Transactional 
    public void deleteMediaAssetFromAlbum(UUID id, User user, UUID albumId) {
        MediaAsset mediaAsset =  getByIdAndUser(id, user);

        Album a = albumService.getAlbum(albumId, user);

        albumItemService.deleteMediaAssetFromAlbum(mediaAsset, a);;
        
        StoredFile storedFile = mediaAsset.getStoredFile();
        mediaAssetRepository.delete(mediaAsset);

        List<MediaAsset> remaining = mediaAssetRepository.findByStoredFile(storedFile);

        if(remaining.isEmpty()) {
            TransactionUtils.runAfterCommit(() -> fileService.deleteFile(storedFile.getStoragePath()));
            storedFileService.delete(storedFile);
        }
    }

    public Long getStorageUsed(User user) {
        return mediaAssetRepository.getUserStorageUsed(user);
    }

    public MediaAsset getByOwnerAndStoredFile(User owner, StoredFile sf) {
        return mediaAssetRepository.findByOwnerAndStoredFile(owner, sf).orElse(null);
    }

    public void markThumbnailReady(UUID id) {
        MediaAsset ma = getById(id);
        StoredFile sf = ma.getStoredFile();
        sf.setHasThumbnail(true);
        storedFileService.save(sf);
    }


    public long countByOwner(User user) {
        return mediaAssetRepository.countByOwner(user);
    }

    private ScrollPosition decodeCursor(String cursor) {
        if (cursor == null || cursor.isBlank())
            return ScrollPosition.keyset();
        try {
            String raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            String[] parts = raw.split("\\|");
            Map<String, Object> keys = new LinkedHashMap<>();
            keys.put("takenAt", Instant.parse(parts[0]));
            keys.put("id", UUID.fromString(parts[1]));
            return ScrollPosition.forward(keys);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Curseur invalide");
        }
    }

    private String encodeCursor(KeysetScrollPosition pos) {
        Map<String, Object> keys = pos.getKeys();
        String raw = keys.get("takenAt") + "|" + keys.get("id");
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }


    public MediaAssetWindow getScroll(String cursor, int size, boolean asc, User user, FileType type, UUID albumId) {
        MediaAssetFilter filter;
        if(albumId == null) 
            filter = new MediaAssetFilter(user, type, albumService.getRootAlbum(user).getId());
        else {
            albumService.checkAlbumValid(albumId, user);
            filter = new MediaAssetFilter(user, type, albumId);
        }

        Sort sort = asc
            ? Sort.by("takenAt", "id").ascending()
            : Sort.by("takenAt", "id").descending();

        ScrollPosition position = decodeCursor(cursor);

        Specification<MediaAsset> specs = MediaAssetSpecs.fromFilter(filter);

        Window<MediaAsset> window = mediaAssetRepository.findBy(specs, q -> q
            .sortBy(sort)
            .limit(size)
            .scroll(position)
        );

        String next = (window.hasNext() && !window.isEmpty()) 
            ? encodeCursor( (KeysetScrollPosition) window.positionAt(window.size() - 1))
            : null ;

        
        return new MediaAssetWindow(window.getContent(), next);
    }


    public List<MediaAsset> getFromAlbum(Album a, User owner) {
        MediaAssetFilter filter = new MediaAssetFilter(owner, null, a.getId());
        Specification<MediaAsset> spec = MediaAssetSpecs.fromFilter(filter);

        return mediaAssetRepository.findAll(spec);
    }

    public void deleteAll(List<UUID> assetIds) {
        if(assetIds.isEmpty()) return;

        mediaAssetRepository.deleteAllById(assetIds);
    }

    public void deleteOrphans(List<UUID> assetIds) {
        if (assetIds.isEmpty())
            return;
        List<UUID> orphans = assetIds.stream()
                .filter(id -> !albumItemService.existsByMediaAssetId(id))
                .toList();
        mediaAssetRepository.deleteAllById(orphans);
    }
}
