package com.github.sbonjour.my_cloud.dto;

import java.time.Instant;
import java.util.UUID;

import com.github.sbonjour.my_cloud.entity.Album;

public record AlbumSummaryResponse(
        UUID id,
        Instant createdAt,
        String name,
        UUID parentId) {
    public static AlbumSummaryResponse from(Album album) {
        return new AlbumSummaryResponse(album.getId(), album.getCreatedAt(), album.getName(), album.getParent() == null ? null : album.getParent().getId());
    }
}
