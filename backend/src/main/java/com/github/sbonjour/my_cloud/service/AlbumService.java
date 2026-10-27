package com.github.sbonjour.my_cloud.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.User;
import com.github.sbonjour.my_cloud.exception.ConflictException;
import com.github.sbonjour.my_cloud.exception.InternalServerErrorException;
import com.github.sbonjour.my_cloud.exception.NotFoundException;
import com.github.sbonjour.my_cloud.repository.AlbumRepository;
import com.github.sbonjour.my_cloud.specification.AlbumSpecs;

import lombok.RequiredArgsConstructor;

@Service 
@RequiredArgsConstructor 
public class AlbumService {
    private final AlbumRepository repository;

    @Autowired 
    @Lazy 
    private MediaAssetService mediaAssetService;

    public void checkAlbumValid(UUID albumId, User owner) {
        if (albumId == null)
            return;
        if (!repository.existsByIdAndOwner(albumId, owner)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Album not found");
        }
    }

    public Album getAlbum(UUID albumId, User owner) {
        if(albumId == null) return getRootAlbum(owner);
        return repository.findByIdAndOwner(albumId, owner).orElseThrow(() -> new NotFoundException("Album not found"));
    }

    public List<Album> getAlbums(UUID parentId, User owner) {
        Specification<Album> specs; 
        if(parentId == null) specs = Specification.allOf(
            AlbumSpecs.hasOwner(owner),
            AlbumSpecs.hasParent(getRootAlbum(owner))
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
        Album parent;
        if(parentId == null)
            parent = getRootAlbum(owner);
        else 
            parent = getAlbum(parentId, owner);

        if(repository.existsByNameAndOwner(name, owner))
            throw new ConflictException("Album with this name already exists");


        Album album = Album.builder()
            .name(name)
            .parent(parent)
            .owner(owner)
            .build();

        return repository.save(album);
    }

    public Album getRootAlbum(User owner) {
        return repository.findByNameAndOwner("_ROOT_", owner).orElseThrow(() -> new InternalServerErrorException("Error server, please report to maintainer"));
    }

    public List<Album> getRootAlbums(User owner) {
        return getAlbums(null, owner);
    }

    @Transactional
    public void deleteAlbum(UUID albumId, User owner) {
        Album a = getAlbum(albumId, owner);
        if (a.getParent() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot delete root album");
        }

        // collecter l'album et tous ses descendants
        List<Album> toDelete = new ArrayList<>();
        collectDescendants(a, toDelete);

        // ids des assets de tous ces albums, avant suppression
        Set<UUID> assetIds = new HashSet<>();
        for (Album album : toDelete) {
            mediaAssetService.getFromAlbum(album, owner).forEach(m -> assetIds.add(m.getId()));
        }

        // supprimer des feuilles vers la racine (enfants avant parents)
        Collections.reverse(toDelete);
        for (Album album : toDelete) {
            repository.delete(album);
        }
        repository.flush();

        // optionnel : seulement si vous voulez supprimer les assets orphelins
        mediaAssetService.deleteOrphans(List.copyOf(assetIds));
    }

    private void collectDescendants(Album album, List<Album> acc) {
        acc.add(album);
        for (Album child : repository.findByParent(album)) {
            collectDescendants(child, acc);
        }
    }
    
}
