package com.github.sbonjour.my_cloud.specification;

import java.util.UUID;

import org.springframework.data.jpa.domain.Specification;

import com.github.sbonjour.my_cloud.FileType;
import com.github.sbonjour.my_cloud.entity.AlbumItem;
import com.github.sbonjour.my_cloud.entity.MediaAsset;
import com.github.sbonjour.my_cloud.entity.User;
import com.github.sbonjour.my_cloud.filter.MediaAssetFilter;

import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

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
            Subquery<Integer> subquery = query.subquery(Integer.class); // Integer just for syntax, to get a subquey
            Root<AlbumItem> albumItem = subquery.from(AlbumItem.class);

            subquery.select(cb.literal(1)).where(
                cb.equal(albumItem.get("album").get("id"), albumId),
                cb.equal(albumItem.get("mediaAsset"), root)
                );
            return cb.exists(subquery);
        };
    }


    public static Specification<MediaAsset> fromFilter(MediaAssetFilter filter) {
        return Specification.allOf(
            hasOwner(filter.owner()),
            inAlbum(filter.albumId(), filter.owner()),
            hasFileType(filter.fileType()));
    }
}
