package com.github.sbonjour.my_cloud.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.User;

public interface AlbumRepository extends JpaRepository<Album, UUID>, JpaSpecificationExecutor<Album> {
    boolean existsByIdAndOwner(UUID albumId, User owner);

    boolean existsByNameAndOwner(String name, User owner);

    Optional<Album> findByIdAndOwner(UUID albumId, User owner);

    List<Album> findByOwnerAndParent(User owner, Album parent);

    Optional<Album> findByNameAndOwner(String rootAlbum, User owner);

    Album[] findByParent(Album album);
}
