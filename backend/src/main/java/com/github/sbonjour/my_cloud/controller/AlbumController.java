package com.github.sbonjour.my_cloud.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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






    public record CreateAlbumRequest(
        @NotBlank(message = "name is required") String name,
        UUID parentId
    ) {}

}
