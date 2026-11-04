package com.github.sbonjour.my_cloud.specification;

import org.springframework.data.jpa.domain.Specification;

import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.User;

/**
 * JPA specifications used to filter albums.
 */
public class AlbumSpecs {

    /**
     * Matches the albums whose parent is the given album.
     *
     * @param parent the parent album
     * @return the specification
     */
    public static Specification<Album> hasParent(Album parent) {
        return (root, query, cb) -> cb.equal(root.get("parent"), parent);
    }

    /**
     * Matches the albums owned by the given user.
     *
     * @param owner the owner of the albums
     * @return the specification
     */
    public static Specification<Album> hasOwner(User owner) {
        return (root, query, cb) -> cb.equal(root.get("owner"), owner);
    }
}