package com.github.sbonjour.my_cloud.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.github.sbonjour.my_cloud.FileType;
import com.github.sbonjour.my_cloud.MediaAssetWindow;
import com.github.sbonjour.my_cloud.dto.MediaAssetDetailResponse;
import com.github.sbonjour.my_cloud.dto.MediaAssetSummaryResponse;
import com.github.sbonjour.my_cloud.entity.MediaAsset;
import com.github.sbonjour.my_cloud.entity.User;
import com.github.sbonjour.my_cloud.service.MediaAssetService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class MediaAssetController {
    private final MediaAssetService mediaAssetService;

    @GetMapping("media-assets/count")
    public ResponseEntity<Long> getCount(@AuthenticationPrincipal User user) {
        long count = mediaAssetService.countByOwner(user);
        return ResponseEntity.ok(count);
    }
    
    @PatchMapping("/media/{id}/thumbnail-ready")
    public ResponseEntity<?> markThumbnailReady(@PathVariable("id") UUID id) {
        mediaAssetService.markThumbnailReady(id);
        return ResponseEntity.ok(null);
    }

    /**
     * Retrieves the actual media file for a given media asset ID.
     *
     * The file is served with the appropriate MIME type. Access is
     * restricted to the owner of the media asset.
     *
     * @param id   the UUID of the media asset
     * @param user the authenticated user (injected by Spring Security)
     * @return 200 OK with the file as a Resource, or 404 if not found
     */
    @GetMapping("/media/{id}.{ext}")
    public ResponseEntity<Resource> getMediaAsset(@PathVariable("id") UUID id, @PathVariable ("ext") String ext ,@AuthenticationPrincipal User user) {
        

        MediaAsset mediaAsset = mediaAssetService.getByIdAndUser(id, user);

        // TODO
        // Resource file = mediaAssetService.load(id, ext, user);
        Resource file = new FileSystemResource(mediaAsset.getStoredFile().getStoragePath());

        return ResponseEntity
                .ok()
                .contentType(MediaType.parseMediaType(mediaAsset.getStoredFile().getMediaType()))
                .body(file);
    }

    @GetMapping("/media/{id}/thumbnail")
    public ResponseEntity<Resource> getMediaAssetThumbnail(@PathVariable("id") UUID id, @AuthenticationPrincipal User user) {
        MediaAsset mediaAsset = mediaAssetService.getByIdAndUser(id, user);

        Resource file = new FileSystemResource(mediaAsset.getStoredFile().getThumbnailPath());

        return ResponseEntity
                .ok()
                .contentType(MediaType.parseMediaType("image/webp"))
                .body(file);
    }

    /**
     * Retrieves the metadata for a given media asset ID.
     *
     * The response includes the public representation of the media asset.
     * Access is restricted to the owner of the media asset.
     *
     * @param id   the UUID of the media asset
     * @param user the authenticated user (injected by Spring Security)
     * @return 200 OK with MediaAssetResponse, or 404 if not found
     */
    @GetMapping("/media-assets/{id}")
    public ResponseEntity<MediaAssetDetailResponse> getMediaAssetInfo(@PathVariable("id") UUID id,
            @AuthenticationPrincipal User user) {
        MediaAsset mediaAsset = mediaAssetService.getByIdAndUser(id, user);
        return ResponseEntity.ok(MediaAssetDetailResponse.fromEntity(mediaAsset));
    }

    /**
     * Deletes a media asset for the authenticated user.
     *
     * The media asset is removed from the database and the associated
     * stored file is deleted if it is no longer referenced by any other
     * media assets. Access is restricted to the owner of the media asset.
     *
     * @param id   the UUID of the media asset to delete
     * @param albumId The UUID of the album where the media asset is
     * @param user the authenticated user (injected by Spring Security)
     * @return 204 No Content if deletion was successful, or 404 if not found
     */
    @DeleteMapping("/media-assets/{id}")
    public ResponseEntity<Void> deleteMediaAsset(@PathVariable("id") UUID id, @AuthenticationPrincipal User user,
            @RequestParam(required = false) UUID albumId) {
        mediaAssetService.deleteMediaAssetFromAlbum(id, user, albumId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Retrieves the total storage size used by the authenticated user's media assets.
     * @param user the authenticated user (injected by Spring Security)
     * @return 200 OK with the total size in bytes
     */
    @GetMapping("/storage")
    public ResponseEntity<Long> getUserMediaAssetsSize(@AuthenticationPrincipal User user) {
        Long size = mediaAssetService.getStorageUsed(user);

        return ResponseEntity.ok(size);
    }

    @GetMapping("/media-assets")
    public ResponseEntity<MediaAssetWindowResponse> getMediaAssetsList(@AuthenticationPrincipal User user,
            @RequestParam(required = false) String cursor, @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "DESC") OrderValues order, @RequestParam (required = false) FileType type, @RequestParam (required = false) UUID albumId) {
        // refactor les appels pour l'album
        MediaAssetWindow window2 = mediaAssetService.getScroll(cursor, size, order.equals(OrderValues.ASC), user, type, albumId);

        return ResponseEntity.ok(MediaAssetWindowResponse.from(window2));
    }

    private record MediaAssetWindowResponse(List<MediaAssetSummaryResponse> items, String nextCursor) {
        public static MediaAssetWindowResponse from(MediaAssetWindow window) {
            return new MediaAssetWindowResponse(window.items().stream().map(MediaAssetSummaryResponse::fromEntity).toList(), window.nextCursor());
        }
    }

    private enum OrderValues {
        DESC, ASC
    }
}
