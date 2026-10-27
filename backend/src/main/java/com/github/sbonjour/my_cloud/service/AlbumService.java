package com.github.sbonjour.my_cloud.service;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.User;
import com.github.sbonjour.my_cloud.exception.ConflictException;
import com.github.sbonjour.my_cloud.exception.NotFoundException;
import com.github.sbonjour.my_cloud.repository.AlbumRepository;
import com.github.sbonjour.my_cloud.specification.AlbumSpecs;

import lombok.RequiredArgsConstructor;

@Service 
@RequiredArgsConstructor 
public class AlbumService {
    private final AlbumRepository repository;

    public void checkAlbumValid(UUID albumId, User owner) {
        if (albumId == null)
            return;
        if (!repository.existsByIdAndOwner(albumId, owner)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Album not found");
        }
    }

    public Album getAlbum(UUID albumId, User owner) {
        if(albumId == null) return null;
        return repository.findByIdAndOwner(albumId, owner).orElseThrow(() -> new NotFoundException("Album not found"));
    }

    public List<Album> getAlbums(UUID parentId, User owner) {
        Specification<Album> specs; 
        if(parentId == null) specs = Specification.allOf(
            AlbumSpecs.hasOwner(owner),
            AlbumSpecs.hasParent(null)
        );
        else {
            Album parent = getAlbum(parentId, owner);
            specs = Specification.allOf(
                AlbumSpecs.hasParent(parent),
                AlbumSpecs.hasOwner(owner)
            );
        }
        return repository.findAll(specs, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    public Album createAlbum(String name, UUID parentId, User owner) {
        Album parent = getAlbum(parentId, owner);

        if(repository.existsByName(name))
            throw new ConflictException("Album with this name already exists");


        Album album = Album.builder()
            .name(name)
            .parent(parent)
            .owner(owner)
            .build();

        return repository.save(album);
    }

    public List<Album> getRootAlbums(User owner) {
        return getAlbums(null, owner);
    }
    
}
