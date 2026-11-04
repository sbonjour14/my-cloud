package com.github.sbonjour.my_cloud.dto;

import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.User;

import java.time.Instant;
import java.util.UUID;

/**
 * Public representation of a user.
 *
 * @param id          the id of the user
 * @param email       the email of the user
 * @param displayName the display name of the user
 * @param role        the role of the user
 * @param createdAt   the date and time the account was created
 * @param rootAlbumId the id of the user's root album
 */
public record UserResponse(
        UUID id,
        String email,
        String displayName,
        User.Role role,
        Instant createdAt,
        UUID rootAlbumId) {

    /**
     * Builds a UserResponse from a user and their root album.
     *
     * @param user the user entity
     * @param root the root album of the user
     * @return the public representation of the user
     */
    public static UserResponse fromEntity(User user, Album root) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getRole(),
                user.getCreatedAt(),
                root.getId());
    }
}