package com.github.sbonjour.my_cloud.specification;

import org.springframework.data.jpa.domain.Specification;

import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.AlbumItem;
import com.github.sbonjour.my_cloud.entity.MediaAsset;

public class AlbumItemSpecs {
    public static Specification<AlbumItem> inAlbum(Album a) {
        return (root, query, cb) -> cb.equal(root.get("album"), a);
    }
    public static Specification<AlbumItem> isMedia(MediaAsset ma) {
        return (root, query, cb) -> cb.equal(root.get("mediaAsset"), ma);
    }
}