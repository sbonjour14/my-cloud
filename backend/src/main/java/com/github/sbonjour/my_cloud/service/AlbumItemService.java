package com.github.sbonjour.my_cloud.service;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.AlbumItem;
import com.github.sbonjour.my_cloud.entity.MediaAsset;
import com.github.sbonjour.my_cloud.repository.AlbumItemRepository;
import com.github.sbonjour.my_cloud.specification.AlbumItemSpecs;

import lombok.RequiredArgsConstructor;

@Service 
@RequiredArgsConstructor 
public class AlbumItemService {

    private final AlbumItemRepository repository;

    public void addMediaAssetInAlbum(Album a, MediaAsset ma) {
        if(a == null) return;
        repository.save(AlbumItem.builder().mediaAsset(ma).album(a).build());
    }

    @Transactional 
    public void deleteMediaAssetsFromAlbum(Album a) {
        if(a == null) return;
        Specification<AlbumItem> spec = AlbumItemSpecs.inAlbum(a);
        List<AlbumItem> toDelete = repository.findAll(spec);
        
        repository.deleteAll(toDelete);
    }
    
    @Transactional
    public void deleteMediaAssetFromAlbum(MediaAsset ma, Album a) {
        if (a == null)
            return;
        Specification<AlbumItem> spec = Specification.allOf(
                AlbumItemSpecs.isMedia(ma),
                AlbumItemSpecs.inAlbum(a));
        List<AlbumItem> toDelete = repository.findAll(spec);

        repository.deleteAll(toDelete);
    }

    public boolean existsByMediaAssetId(UUID id) {
        return repository.existsByMediaAssetId(id);
    }

}
