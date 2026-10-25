package com.github.sbonjour.my_cloud.service;

import java.util.List;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.User;
import com.github.sbonjour.my_cloud.exception.NotFoundException;
import com.github.sbonjour.my_cloud.repository.AlbumRepository;

import lombok.RequiredArgsConstructor;

@Service 
@RequiredArgsConstructor 
public class AlbumService {
    private final AlbumRepository repository;

    public Album createAlbum(String name, UUID parentId, User owner) {

        Album parent = repository.findById(parentId).orElseThrow(() -> new NotFoundException("Can not find album with id: " + parentId));

        if(!parent.getId().equals(owner.getId()))
            throw new AccessDeniedException("Your are not allowed to access this resource");

        Album album = Album.builder()
            .name(name)
            .parent(parent)
            .owner(owner)
            .build();

        return repository.save(album);
    }

    public List<Album> getRootAlbums(User owner) {
        return repository.findByOwnerAndParentIsNull(owner);
    }
    
}
