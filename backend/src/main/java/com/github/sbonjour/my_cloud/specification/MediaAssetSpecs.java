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

/**
 * JPA specifications used to filter media assets.
 */
public class MediaAssetSpecs {

    private MediaAssetSpecs() {
    }

    /**
     * Matches the media assets owned by the given user.
     * This specification should always be applied, so that a user never
     * accesses the media assets of another user.
     *
     * @param owner the owner of the media assets
     * @return the specification
     */
    public static Specification<MediaAsset> hasOwner(User owner) {
        return (root, query, cb) -> cb.equal(root.get("owner"), owner);
    }

    /**
     * Matches the media assets of the given file type.
     * If {@code fileType} is null, the filter is ignored and every media asset
     * matches.
     *
     * @param fileType the file type to filter on, or null to ignore this filter
     * @return the specification
     */
    public static Specification<MediaAsset> hasFileType(FileType fileType) {
        if (fileType == null)
            return (r, q, cb) -> cb.conjunction();
        return (root, query, cb) -> cb.equal(root.get("fileType"), fileType);
    }

    /**
     * Matches the media assets that belong to the given album.
     * The check is done with a subquery on the album items.
     *
     * @param albumId the id of the album
     * @param owner   the owner of the album (currently not used by the query)
     * @return the specification
     */
    public static Specification<MediaAsset> inAlbum(UUID albumId, User owner) {
        return (root, query, cb) -> {
            Subquery<Integer> subquery = query.subquery(Integer.class);
            Root<AlbumItem> albumItem = subquery.from(AlbumItem.class);

            // the media asset belongs to this album
            subquery.select(cb.literal(1)).where(
                    cb.equal(albumItem.get("album").get("id"), albumId),
                    cb.equal(albumItem.get("mediaAsset"), root));
            return cb.exists(subquery);
        };
    }
    
    /**
     * Matches media assets depending on whether they are in the trash.
     *
     * @param deleted {@code true} to match deleted assets (those with a non-null
     *                {@code deletedAt}),
     *                {@code false} to match active assets (those with a null
     *                {@code deletedAt})
     * @return the specification
     */
    public static Specification<MediaAsset> isDeleted(boolean deleted) {
        if (deleted)
            return (root, query, cb) -> cb.isNotNull(root.get("deletedAt"));
        return (root, query, cb) -> cb.isNull(root.get("deletedAt"));
    }


    /**
     * Builds a specification combining all the criteria of a filter:
     * owner, album and file type.
     *
     * @param filter the filter describing the criteria
     * @return the combined specification
     */
    public static Specification<MediaAsset> fromFilter(MediaAssetFilter filter) {
        return Specification.allOf(
                hasOwner(filter.owner()),
                inAlbum(filter.albumId(), filter.owner()),
                hasFileType(filter.fileType()),
                isDeleted(filter.deleted()));
    }
}