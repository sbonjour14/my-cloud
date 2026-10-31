package com.github.sbonjour.my_cloud.specification;

import org.springframework.data.jpa.domain.Specification;

import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.AlbumItem;
import com.github.sbonjour.my_cloud.entity.MediaAsset;

/**
 * JPA specifications used to filter album items.
 */
public class AlbumItemSpecs {

    /**
     * Matches the items that belong to the given album.
     *
     * @param a the album
     * @return the specification
     */
    public static Specification<AlbumItem> inAlbum(Album a) {
        return (root, query, cb) -> cb.equal(root.get("album"), a);
    }

    /**
     * Matches the items that reference the given media asset.
     *
     * @param ma the media asset
     * @return the specification
     */
    public static Specification<AlbumItem> isMedia(MediaAsset ma) {
        return (root, query, cb) -> cb.equal(root.get("mediaAsset"), ma);
    }
}