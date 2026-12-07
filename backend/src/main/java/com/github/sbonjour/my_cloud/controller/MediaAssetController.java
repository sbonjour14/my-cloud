package com.github.sbonjour.my_cloud.controller;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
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

    /**
     * Counts the total number of media assets owned by the authenticated user.
     *
     * @param user the authenticated user (injected by Spring Security)
     * @return 200 OK with the total number of media assets
     */
    @GetMapping("media-assets/count")
    public ResponseEntity<Long> getCount(@AuthenticationPrincipal User user) {
        long count = mediaAssetService.countByOwner(user);
        return ResponseEntity.ok(count);
    }

    /**
     * Marks the thumbnail of a media asset as ready.
     * Once marked, the thumbnail can be retrieved through the thumbnail endpoint.
     *
     * @param id the UUID of the media asset
     * @return 200 OK with no body
     */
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
     * @param ext  the file extension (currently not used to resolve the file)
     * @param user the authenticated user (injected by Spring Security)
     * @return 200 OK with the file as a Resource, or 404 if not found
     */
    @GetMapping("/media/{id}.{ext}")
    public ResponseEntity<Resource> getMediaAsset(@PathVariable("id") UUID id, @PathVariable("ext") String ext,
            @AuthenticationPrincipal User user) {

        MediaAsset mediaAsset = mediaAssetService.getByIdAndUser(id, user);

        // TODO
        // Resource file = mediaAssetService.load(id, ext, user);
        Resource file = new FileSystemResource(mediaAsset.getStoredFile().getStoragePath());

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.maxAge(365, TimeUnit.DAYS).cachePrivate().immutable())
                .contentType(MediaType.parseMediaType(mediaAsset.getStoredFile().getMediaType()))
                .body(file);
    }



    /**
     * Retrieves the thumbnail of a given media asset ID.
     *
     * The thumbnail is always served as {@code image/webp}. Access is
     * restricted to the owner of the media asset.
     *
     * @param id   the UUID of the media asset
     * @param user the authenticated user (injected by Spring Security)
     * @return 200 OK with the thumbnail as a Resource, or 404 if not found
     */
    @GetMapping("/media/{id}/thumbnail")
    public ResponseEntity<Resource> getMediaAssetThumbnail(@PathVariable("id") UUID id,
            @AuthenticationPrincipal User user) {
        MediaAsset mediaAsset = mediaAssetService.getByIdAndUser(id, user);

        Resource file = new FileSystemResource(mediaAsset.getStoredFile().getThumbnailPath());

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.maxAge(365, TimeUnit.DAYS).cachePrivate().immutable())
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
     * @return 200 OK with MediaAssetDetailResponse, or 404 if not found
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
     * @param id      the UUID of the media asset to delete
     * @param user    the authenticated user (injected by Spring Security)
     * @param albumId the UUID of the album the media asset is removed from
     *                (optional)
     * @return 204 No Content if deletion was successful, or 404 if not found
     */
    @DeleteMapping("/media-assets/{id}")
    public ResponseEntity<Void> deleteMediaAsset(@PathVariable("id") UUID id, @AuthenticationPrincipal User user,
            @RequestParam(required = false) UUID albumId) {
        mediaAssetService.deleteMediaAssetFromAlbum(id, user, albumId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Retrieves the total storage size used by the authenticated user's media
     * assets.
     *
     * @param user the authenticated user (injected by Spring Security)
     * @return 200 OK with the total size in bytes
     */
    @GetMapping("/storage")
    public ResponseEntity<Long> getUserMediaAssetsSize(@AuthenticationPrincipal User user) {
        Long size = mediaAssetService.getStorageUsed(user);

        return ResponseEntity.ok(size);
    }

    /**
     * Retrieves a page of media assets of the authenticated user, using
     * cursor-based pagination.
     *
     * Results can be filtered by file type and by album, and sorted in ascending
     * or descending order. To get the next page, send the {@code nextCursor}
     * returned by the previous response as the {@code cursor} parameter.
     *
     * @param user    the authenticated user (injected by Spring Security)
     * @param cursor  the cursor of the page to retrieve (optional, first page if
     *                null)
     * @param size    the number of items per page (default 20)
     * @param order   the sort order, {@code ASC} or {@code DESC} (default
     *                {@code DESC})
     * @param type    filters on the file type (optional)
     * @param albumId filters on the album (optional)
     * @return 200 OK with the items of the page and the cursor of the next page
     */
    @GetMapping("/media-assets")
    public ResponseEntity<MediaAssetWindowResponse> getMediaAssetsList(@AuthenticationPrincipal User user,
            @RequestParam(required = false) String cursor, @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "DESC") OrderValues order, @RequestParam(required = false) FileType type,
            @RequestParam(required = false) UUID albumId) {
        // refactor les appels pour l'album
        MediaAssetWindow window = mediaAssetService.getScroll(cursor, size, order.equals(OrderValues.ASC), user, type,
                albumId);

        return ResponseEntity.ok(MediaAssetWindowResponse.from(window));
    }

    /**
     * A page of media assets.
     *
     * @param items      the media assets of the page
     * @param nextCursor the cursor to use to retrieve the next page (null if there
     *                   is none)
     */
    private record MediaAssetWindowResponse(List<MediaAssetSummaryResponse> items, String nextCursor) {
        public static MediaAssetWindowResponse from(MediaAssetWindow window) {
            return new MediaAssetWindowResponse(
                    window.items().stream().map(MediaAssetSummaryResponse::fromEntity).toList(), window.nextCursor());
        }
    }

    /**
     * Sort order accepted by the media assets listing.
     */
    private enum OrderValues {
        DESC, ASC
    }
}
