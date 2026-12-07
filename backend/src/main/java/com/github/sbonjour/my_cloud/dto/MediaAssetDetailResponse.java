package com.github.sbonjour.my_cloud.dto;

import java.time.Instant;
import java.util.UUID;

import com.github.sbonjour.my_cloud.FileType;

/**
 * Detailed representation of a media asset.
 *
 * @param id           the id of the media asset
 * @param filename     the original name of the file
 * @param url          the relative URL to retrieve the file
 * @param thumbnailUrl the relative URL to retrieve the thumbnail
 * @param createdAt    the date and time the media asset was created (uploaded)
 * @param takenAt      the date and time the media was taken (for example from
 *                     its metadata), may be null
 * @param hasThumbnail true if a thumbnail is available for this media asset
 * @param type         the type of the file
 */
public record MediaAssetDetailResponse(
        UUID id,
        String filename,
        String url,
        String thumbnailUrl,
        Instant createdAt,
        Instant takenAt,
        boolean hasThumbnail,
        FileType type) {

    /**
     * Builds a MediaAssetDetailResponse from a media asset.
     *
     * @param mediaAsset the media asset entity
     * @return the detailed representation of the media asset
     */
    public static MediaAssetDetailResponse fromEntity(com.github.sbonjour.my_cloud.entity.MediaAsset mediaAsset) {
        return new MediaAssetDetailResponse(
                mediaAsset.getId(),
                mediaAsset.getFilename(),
                "/media/" + mediaAsset.getId() + "." + mediaAsset.getStoredFile().getMediaType().split("/")[1],
                "/media/" + mediaAsset.getId() + "/thumbnail",
                mediaAsset.getCreatedAt(),
                mediaAsset.getTakenAt(),
                mediaAsset.getStoredFile().isHasThumbnail(),
                mediaAsset.getFileType());
    }
}