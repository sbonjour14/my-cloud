package com.github.sbonjour.my_cloud.dto;

import java.time.Instant;
import java.util.UUID;

import com.github.sbonjour.my_cloud.entity.Album;

/**
 * Summary representation of an album.
 *
 * @param id        the id of the album
 * @param createdAt the date and time the album was created
 * @param name      the name of the album
 * @param parentId  the id of the parent album, or null if this is the root
 *                  album
 */
public record AlbumSummaryResponse(
        UUID id,
        Instant createdAt,
        String name,
        UUID parentId) {

    /**
     * Builds an AlbumSummaryResponse from an album.
     *
     * @param album the album entity
     * @return the summary representation of the album
     */
    public static AlbumSummaryResponse from(Album album) {
        return new AlbumSummaryResponse(album.getId(), album.getCreatedAt(), album.getName(),
                album.getParent() == null ? null : album.getParent().getId());
    }
}
