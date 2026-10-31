package com.github.sbonjour.my_cloud.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.github.sbonjour.my_cloud.dto.AlbumSummaryResponse;
import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.User;
import com.github.sbonjour.my_cloud.service.AlbumService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class AlbumController {
    private final AlbumService service;

    /**
     * Creates an album for the authenticated user.
     * If {@code parentId} is not provided, the album is created in the root album.
     * Otherwise, it is created inside the album with this id.
     *
     * @param body payload containing the album name and the optional parent id
     * @param user the authenticated user sending the request
     * @return 201 CREATED with the created album
     */
    @PostMapping("/albums")
    public ResponseEntity<AlbumSummaryResponse> createAlbum(@Valid @RequestBody CreateAlbumRequest body,
            @AuthenticationPrincipal User user) {
        Album album = service.createAlbum(body.name(), body.parentId(), user);
        return ResponseEntity.status(HttpStatus.CREATED).body(AlbumSummaryResponse.from(album));
    }

    /**
     * Lists the albums of the authenticated user.
     * If {@code parentId} is not provided, returns the albums of the root.
     * Otherwise, returns the albums contained in the album with this id.
     *
     * @param parentId the id of the parent album (optional)
     * @param user     the authenticated user sending the request
     * @return 200 OK with the list of albums
     */
    @GetMapping("/albums")
    public ResponseEntity<List<AlbumSummaryResponse>> getAlbums(@RequestParam(required = false) UUID parentId,
            @AuthenticationPrincipal User user) {
        List<Album> albums = service.getAlbums(parentId, user);
        return ResponseEntity.status(HttpStatus.OK)
                .body(albums.stream().map(album -> AlbumSummaryResponse.from(album)).toList());
    }

    /**
     * Retrieves the root album of the authenticated user.
     *
     * @param user the authenticated user sending the request
     * @return 200 OK with the root album
     */
    @GetMapping("/albums/root")
    public ResponseEntity<AlbumSummaryResponse> getAlbumRoot(@AuthenticationPrincipal User user) {
        Album album = service.getRootAlbum(user);
        return ResponseEntity.status(HttpStatus.OK).body(AlbumSummaryResponse.from(album));
    }

    /**
     * Deletes the album with the given id.
     * All the media assets contained in the album are deleted as well,
     * as well as all its sub-albums (and their own media assets).
     *
     * @param id   the id of the album to delete
     * @param user the authenticated user sending the request
     * @return 204 NO CONTENT if successfully deleted
     */
    @DeleteMapping("/albums/{id}")
    public ResponseEntity<?> deleteAlbum(@PathVariable UUID id, @AuthenticationPrincipal User user) {
        service.deleteAlbum(id, user);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    /**
     * Payload used to create an album.
     *
     * @param name     the name of the album (required, must not be blank)
     * @param parentId the id of the parent album (optional, the root is used if
     *                 null)
     */
    public record CreateAlbumRequest(
            @NotBlank(message = "name is required") String name,
            UUID parentId) {
    }
}
