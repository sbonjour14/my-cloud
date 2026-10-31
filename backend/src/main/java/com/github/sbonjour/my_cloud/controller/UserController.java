package com.github.sbonjour.my_cloud.controller;

import com.github.sbonjour.my_cloud.dto.UserResponse;
import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.User;
import com.github.sbonjour.my_cloud.service.AlbumService;

import lombok.RequiredArgsConstructor;


import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class UserController {
    private final AlbumService service;

    /**
     * Retrieves the currently authenticated user's information.
     *
     * The user is obtained from the Spring Security context, which is
     * automatically populated from the JWT token provided in the request.
     * The response includes a public representation of the user, along with
     * the id of their root album.
     *
     * @param user the authenticated user (injected by Spring Security)
     * @return 200 OK with a UserResponse containing the user details
     */
    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(@AuthenticationPrincipal User user) {

        Album album = service.getRootAlbum(user);
        return ResponseEntity.ok(UserResponse.fromEntity(user, album));
    }
}