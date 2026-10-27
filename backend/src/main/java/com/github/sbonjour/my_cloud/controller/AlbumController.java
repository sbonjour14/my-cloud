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




    @PostMapping ("/albums")
    public ResponseEntity<AlbumSummaryResponse> createAlbum(@Valid @RequestBody CreateAlbumRequest body, @AuthenticationPrincipal User user) {
        Album album = service.createAlbum(body.name(),body.parentId(), user);
        return ResponseEntity.status(HttpStatus.CREATED).body(AlbumSummaryResponse.from(album));
    }


    @GetMapping("/albums")
    public ResponseEntity<List<AlbumSummaryResponse>> getAlbums(@RequestParam(required = false) UUID parentId, @AuthenticationPrincipal User user) {
        List<Album> albums = service.getAlbums(parentId, user);
        return ResponseEntity.status(HttpStatus.OK).body(albums.stream().map(album -> AlbumSummaryResponse.from(album)).toList());
    }


    @GetMapping("/albums/root")
    public ResponseEntity<AlbumSummaryResponse> getAlbumRoot(@AuthenticationPrincipal User user) {
        Album album = service.getRootAlbum(user);
        return ResponseEntity.status(HttpStatus.OK).body(AlbumSummaryResponse.from(album));
    }

    @DeleteMapping("/albums/{id}")
    public ResponseEntity<?> deleteAlbum(@PathVariable UUID id, @AuthenticationPrincipal  User user) {
        service.deleteAlbum(id, user);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }


    public record CreateAlbumRequest(
        @NotBlank(message = "name is required") String name,
        UUID parentId
    ) {}

}
