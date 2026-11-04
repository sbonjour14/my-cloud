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

/**
 * Service managing albums. Albums form a tree: each user has one root album
 * (named {@code _ROOT_}, without parent), and every other album has exactly one
 * parent.
 */
@Service
@RequiredArgsConstructor
public class AlbumService {

    private final AlbumRepository repository;

    @Autowired
    @Lazy
    private MediaAssetService mediaAssetService;

    /**
     * Checks that an album exists and belongs to the given user.
     * Does nothing if {@code albumId} is null.
     *
     * @param albumId the id of the album to check, may be null
     * @param owner   the expected owner of the album
     * @throws ResponseStatusException with status 404 if the album does not exist
     *                                 or does not belong to the user
     */
    public void checkAlbumValid(UUID albumId, User owner) {
        if (albumId == null)
            return;
        if (!repository.existsByIdAndOwner(albumId, owner)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Album not found");
        }
    }

    /**
     * Retrieves an album of the given user.
     * If {@code albumId} is null, the user's root album is returned.
     *
     * @param albumId the id of the album, or null for the root album
     * @param owner   the owner of the album
     * @return the album
     * @throws NotFoundException            if the album does not exist or does not
     *                                      belong to the user
     * @throws InternalServerErrorException if the root album is requested but
     *                                      cannot be found
     */
    public Album getAlbum(UUID albumId, User owner) {
        if (albumId == null)
            return getRootAlbum(owner);
        return repository.findByIdAndOwner(albumId, owner).orElseThrow(() -> new NotFoundException("Album not found"));
    }

    /**
     * Lists the direct sub-albums of an album, most recent first.
     * If {@code parentId} is null, the sub-albums of the root album are returned.
     *
     * @param parentId the id of the parent album, or null for the root album
     * @param owner    the owner of the albums
     * @return the sub-albums sorted by creation date, descending
     * @throws NotFoundException if the parent album does not exist or does not
     *                           belong to the user
     */
    public List<Album> getAlbums(UUID parentId, User owner) {
        Album parent = getAlbum(parentId, owner);
        Specification<Album> specs = Specification.allOf(
                AlbumSpecs.hasParent(parent),
                AlbumSpecs.hasOwner(owner));

        return repository.findAll(specs, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    /**
     * Creates an album for the given user.
     * If {@code parentId} is null, the album is created inside the user's root
     * album.
     * Album names must be unique across all the albums of a user, not only within
     * the same parent.
     *
     * @param name     the name of the album
     * @param parentId the id of the parent album, or null to use the root album
     * @param owner    the owner of the new album
     * @return the created album
     * @throws NotFoundException if the parent album does not exist or does not
     *                           belong to the user
     * @throws ConflictException if the user already has an album with this name
     */
    public Album createAlbum(String name, UUID parentId, User owner) {
        Album parent = getAlbum(parentId, owner);

        if (repository.existsByNameAndOwner(name, owner))
            throw new ConflictException("Album with this name already exists");

        Album album = Album.builder()
                .name(name)
                .parent(parent)
                .owner(owner)
                .build();

        return repository.save(album);
    }

    /**
     * Creates the root album of a user, named {@code _ROOT_} and without parent.
     * This method is meant to be called once, when the user is registered.
     *
     * @param owner the owner of the root album (must already be saved)
     * @return the created root album
     */
    public Album createRootAlbum(User owner) {
        Album album = Album.builder()
                .name("_ROOT_")
                .parent(null)
                .owner(owner)
                .build();
        return repository.saveAndFlush(album);
    }

    /**
     * Retrieves the root album of the given user.
     *
     * @param owner the owner of the root album
     * @return the root album
     * @throws InternalServerErrorException if the user has no root album
     */
    public Album getRootAlbum(User owner) {
        return repository.findByNameAndOwner("_ROOT_", owner)
                .orElseThrow(() -> new InternalServerErrorException("Error server, please report to maintainer"));
    }

    /**
     * Lists the albums located directly at the root of the user's library.
     *
     * @param owner the owner of the albums
     * @return the albums whose parent is the root album, most recent first
     */
    public List<Album> getRootAlbums(User owner) {
        return getAlbums(null, owner);
    }

    /**
     * Deletes an album, all its sub-albums (recursively), and the media assets
     * they contain if those become orphans.
     * The root album cannot be deleted. Everything is done in a single transaction.
     *
     * @param albumId the id of the album to delete
     * @param owner   the owner of the album
     * @throws NotFoundException       if the album does not exist or does not
     *                                 belong to the user
     * @throws ResponseStatusException with status 400 if the album is the root
     *                                 album
     */
    @Transactional
    public void deleteAlbum(UUID albumId, User owner) {
        Album a = getAlbum(albumId, owner);
        if (a.getParent() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot delete root album");
        }

        // collect the album and all its descendants
        List<Album> toDelete = new ArrayList<>();
        collectDescendants(a, toDelete);

        // ids of the assets of all these albums, before deletion
        Set<UUID> assetIds = new HashSet<>();
        for (Album album : toDelete) {
            mediaAssetService.getFromAlbum(album, owner).forEach(m -> assetIds.add(m.getId()));
        }

        // delete from leaves to root (children before parents)
        Collections.reverse(toDelete);
        for (Album album : toDelete) {
            repository.delete(album);
        }
        repository.flush();

        // delete the assets that no longer belong to any album
        mediaAssetService.deleteOrphans(List.copyOf(assetIds));
    }

    /**
     * Collects an album and all its descendants, parents before children.
     *
     * @param album the album to start from
     * @param acc   the list in which the albums are accumulated
     */
    private void collectDescendants(Album album, List<Album> acc) {
        acc.add(album);
        for (Album child : repository.findByParent(album)) {
            collectDescendants(child, acc);
        }
    }
}