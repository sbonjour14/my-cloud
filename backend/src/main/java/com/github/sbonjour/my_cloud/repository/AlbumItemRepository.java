package com.github.sbonjour.my_cloud.repository;

import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.AlbumItem;
import com.github.sbonjour.my_cloud.entity.MediaAsset;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface AlbumItemRepository extends JpaRepository<AlbumItem, UUID>, JpaSpecificationExecutor<AlbumItem> {

    boolean existsByMediaAssetId(UUID id);

    boolean existsByAlbumAndMediaAsset(Album parent, MediaAsset ma);

}