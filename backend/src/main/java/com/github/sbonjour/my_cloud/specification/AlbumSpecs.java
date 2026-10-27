package com.github.sbonjour.my_cloud.specification;

import org.springframework.data.jpa.domain.Specification;

import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.User;

public class AlbumSpecs {
    public static Specification<Album> hasParent(Album parent) {
        if(parent == null) return (root, query, cb) -> cb.isNull(root.get("parent"));

        return (root, query, cb) -> cb.equal(root.get("parent"), parent);
    }

    public static Specification<Album> hasOwner(User owner) {
        return (root, query, cb) -> cb.equal(root.get("owner"), owner);
    }
}
