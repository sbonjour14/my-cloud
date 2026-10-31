package com.github.sbonjour.my_cloud.service;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.AlbumItem;
import com.github.sbonjour.my_cloud.entity.MediaAsset;
import com.github.sbonjour.my_cloud.repository.AlbumItemRepository;
import com.github.sbonjour.my_cloud.specification.AlbumItemSpecs;

import lombok.RequiredArgsConstructor;

/**
 * Service managing the links between albums and media assets (album items).
 */
@Service
@RequiredArgsConstructor
public class AlbumItemService {

    private final AlbumItemRepository repository;

    /**
     * Adds a media asset to an album. Does nothing if the album is null.
     * The link is written immediately (flush).
     *
     * @param a  the album, may be null
     * @param ma the media asset
     * @throws DataIntegrityViolationException if the media asset is already in the
     *                                         album
     */
    public void addMediaAssetInAlbum(Album a, MediaAsset ma) {
        if (a == null)
            return;
        repository.saveAndFlush(AlbumItem.builder().mediaAsset(ma).album(a).build());
    }

    /**
     * Removes every media asset from an album. Only the links are deleted,
     * not the media assets. Does nothing if the album is null.
     *
     * @param a the album, may be null
     */
    @Transactional
    public void deleteMediaAssetsFromAlbum(Album a) {
        if (a == null)
            return;
        Specification<AlbumItem> spec = AlbumItemSpecs.inAlbum(a);
        List<AlbumItem> toDelete = repository.findAll(spec);
        repository.deleteAll(toDelete);
    }

    /**
     * Removes a media asset from an album. Only the link is deleted, not the
     * media asset. Does nothing if the album is null.
     *
     * @param ma the media asset
     * @param a  the album, may be null
     */
    @Transactional
    public void deleteMediaAssetFromAlbum(MediaAsset ma, Album a) {
        if (a == null)
            return;
        Specification<AlbumItem> spec = Specification.allOf(
                AlbumItemSpecs.isMedia(ma),
                AlbumItemSpecs.inAlbum(a));
        List<AlbumItem> toDelete = repository.findAll(spec);

        repository.deleteAll(toDelete);
    }

    /**
     * Checks whether a media asset is in at least one album.
     *
     * @param id the id of the media asset
     * @return true if the media asset is in at least one album
     */
    public boolean existsByMediaAssetId(UUID id) {
        return repository.existsByMediaAssetId(id);
    }

    /**
     * Checks whether a media asset is in the given album.
     *
     * @param parent the album
     * @param ma     the media asset
     * @return true if the media asset is in the album
     */
    public boolean isMediaAssetInAlbum(Album parent, MediaAsset ma) {
        return repository.existsByAlbumAndMediaAsset(parent, ma);
    }
}