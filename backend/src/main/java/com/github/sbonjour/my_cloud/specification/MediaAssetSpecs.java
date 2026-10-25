package com.github.sbonjour.my_cloud.specification;

import java.util.UUID;

import org.springframework.data.jpa.domain.Specification;

import com.github.sbonjour.my_cloud.FileType;
import com.github.sbonjour.my_cloud.entity.MediaAsset;
import com.github.sbonjour.my_cloud.entity.User;
import com.github.sbonjour.my_cloud.filter.MediaAssetFilter;

public class MediaAssetSpecs {

    private MediaAssetSpecs() {}

    // Toujours appliqué
    public static Specification<MediaAsset> hasOwner(User owner) {
        return (root, query, cb) -> cb.equal(root.get("owner"), owner);
    }

    // Ignoré si null
    public static Specification<MediaAsset> hasFileType(FileType fileType) {
        if (fileType == null) return (r, q, cb) -> cb.conjunction();
        return (root, query, cb) -> cb.equal(root.get("fileType"), fileType);
    }

    // Ignoré si null
    public static Specification<MediaAsset> inAlbum(UUID albumId, User owner) {
        if (albumId == null) return (r, q, cb) -> cb.conjunction();
        return (root, query, cb) -> {
            // TODO : sous-requête (query.subquery(...)) sur AlbumItem :
            //   - album.id = albumId
            //   - album.owner = owner
            //   - mediaAsset = root
            // puis return cb.exists(sub);
            return null;
        };
    }


    public static Specification<MediaAsset> fromFilter(MediaAssetFilter filter) {
        return Specification.allOf(
            hasOwner(filter.owner()),
            inAlbum(filter.albumId(), filter.owner()),
            hasFileType(filter.fileType()));
    }
}
