package com.github.sbonjour.my_cloud.service;

import org.springframework.stereotype.Service;

import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.AlbumItem;
import com.github.sbonjour.my_cloud.entity.MediaAsset;
import com.github.sbonjour.my_cloud.repository.AlbumItemRepository;

import lombok.RequiredArgsConstructor;

@Service 
@RequiredArgsConstructor 
public class AlbumItemService {

    private final AlbumItemRepository repository;

    public void addMediaAssetInAlbum(Album a, MediaAsset ma) {
        if(a == null) return;
        repository.save(AlbumItem.builder().mediaAsset(ma).album(a).build());
    }
    
}
