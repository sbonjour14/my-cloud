package com.github.sbonjour.my_cloud.dto;

import java.time.Instant;
import java.util.UUID;

import com.github.sbonjour.my_cloud.FileType;
import com.github.sbonjour.my_cloud.entity.MediaAsset;

/**
 * Summary representation of a media asset, used in lists.
 *
 * @param id           the id of the media asset
 * @param type         the type of the file
 * @param hasThumbnail true if a thumbnail is available for this media asset
 * @param takenAt      the date used to sort the media asset (the date it was
 *                     taken if known,
 *                     otherwise a fallback date)
 */
public record MediaAssetSummaryResponse(
        UUID id,
        FileType type,
        String mediaType,
        boolean hasThumbnail,
        Instant takenAt) {

    /**
     * Builds a MediaAssetSummaryResponse from a media asset.
     *
     * @param ma the media asset entity
     * @return the summary representation of the media asset
     */
    public static MediaAssetSummaryResponse fromEntity(MediaAsset ma) {
        return new MediaAssetSummaryResponse(ma.getId(), ma.getFileType(), ma.getStoredFile().getMediaType(), ma.getStoredFile().isHasThumbnail(),
                ma.getSortDate());
    }
}
