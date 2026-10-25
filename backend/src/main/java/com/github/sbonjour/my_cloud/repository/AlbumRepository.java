package com.github.sbonjour.my_cloud.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.User;

public interface AlbumRepository extends JpaRepository<Album, UUID> {
    List<Album> findByOwnerAndParentIsNull(User owner);

    boolean existsByIdAndOwner(UUID albumId, User owner);

    boolean existsByName(String name);

    Optional<Album> findByIdAndOwner(UUID albumId, User owner);
}
