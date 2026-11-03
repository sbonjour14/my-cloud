package com.github.sbonjour.my_cloud.controller;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.github.sbonjour.my_cloud.exception.InvalidInputException;
import com.github.sbonjour.my_cloud.FileType;
import com.github.sbonjour.my_cloud.dto.UploadSessionResponse;
import com.github.sbonjour.my_cloud.entity.UploadSession;
import com.github.sbonjour.my_cloud.entity.User;
import com.github.sbonjour.my_cloud.service.FileService;
import com.github.sbonjour.my_cloud.service.UploadSessionService;
import com.github.sbonjour.my_cloud.service.UploadSessionService.InitUploadResult;
import com.github.sbonjour.my_cloud.service.UploadSessionService.WriteChunkResult;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class UploadSessionController {
    private final UploadSessionService uploadSessionService;
    private final FileService fileService;

    /**
     * Initializes an upload session for a file.
     *
     * If a file with the same checksum already exists, no upload is needed and the
     * response contains the URL of the existing media asset. Otherwise, a new
     * upload
     * session is created and the response contains the URL of the session, to which
     * the chunks must then be sent.
     *
     * @param request the file information (name, media type, total size, checksum
     *                and optional parent album id)
     * @param user    the authenticated user (injected by Spring Security)
     * @return 201 CREATED with {@code fileAlreadyExists} and the URL of either the
     *         existing media asset or the new upload session
     */
    @PostMapping("/upload-sessions/init")
    public ResponseEntity<InitUploadSessionResult> initUploadSession(
            @Valid @RequestBody InitUploadSessionRequest request, @AuthenticationPrincipal User user) {
        FileType fileType = fileService.getFileType(request.mediaType.toString());

        InitUploadResult result = uploadSessionService.init(request.filename, request.mediaType, fileType,
                request.totalSize, request.checksum, user, request.parentId());

        return ResponseEntity.status(HttpStatus.CREATED).body(InitUploadSessionResult.from(result));
    }

    /**
     * Retrieves the state of an upload session.
     *
     * The response lists the byte ranges already received (sorted by start offset),
     * so a client can resume an interrupted upload. Access is restricted to the
     * owner of the session.
     *
     * @param id   the UUID of the upload session
     * @param user the authenticated user (injected by Spring Security)
     * @return 200 OK with the status, sizes and uploaded ranges of the session,
     *         or 404 if not found
     */
    @GetMapping("/upload-sessions/{id}")
    public ResponseEntity<UploadSessionResponse> getUploadSession(@PathVariable UUID id,
            @AuthenticationPrincipal User user) {
        UploadSession us = uploadSessionService.getByIdAndUser(id, user);
        return ResponseEntity.ok(UploadSessionResponse.from(us));
    }

    /**
     * Writes a chunk of a file into an upload session.
     *
     * The position of the chunk in the file is given by the {@code Content-Range}
     * header, using the format {@code bytes start-end/total}
     * (for example {@code bytes 0-1048575/5242880}).
     * Once every byte has been received, the upload is complete and the media asset
     * is created.
     *
     * @param id           the UUID of the upload session
     * @param chunk        the chunk of data to write
     * @param contentRange the {@code Content-Range} header describing the chunk
     *                     position
     * @param user         the authenticated user (injected by Spring Security)
     * @return 201 CREATED with the URL of the media asset if the upload is
     *         complete,
     *         or 200 OK with no body if more chunks are expected
     * @throws InvalidInputException if the {@code Content-Range} header is
     *                               malformed
     */
    @PostMapping("/upload-sessions/{id}")
    public ResponseEntity<String> writeChunk(@PathVariable UUID id, @Valid @RequestBody MultipartFile chunk,
            @RequestHeader("Content-Range") String contentRange, @AuthenticationPrincipal User user) {
        Matcher matcher = Pattern.compile("bytes (\\d+)-(\\d+)/(\\d+)").matcher(contentRange);
        if (!matcher.matches()) {
            throw new InvalidInputException("Content-Range header is malformed");
        }
        long start = Long.parseLong(matcher.group(1));
        long end = Long.parseLong(matcher.group(2));

        WriteChunkResult result = uploadSessionService.writeChunk(id, chunk, start, end, user);

        if (result.uploadSession() == null)
            return ResponseEntity.status(HttpStatus.CREATED).body(result.mediaAsset().getUrl());
        return ResponseEntity.ok(null);
    }

    /**
     * Deletes an upload session.
     *
     * Any chunks already received for this session are discarded, and the session
     * can no longer be used to upload data. Only the user who owns the session
     * can delete it.
     *
     * @param id   the UUID of the upload session to delete
     * @param user the authenticated user (injected by Spring Security)
     * @return 204 NO CONTENT if the session was deleted
     * @throws NotFoundException if the upload session does not exist
     */
    @DeleteMapping("/upload-sessions/{id}")
    public ResponseEntity<Void> deleteUploadSession(@PathVariable UUID id, @AuthenticationPrincipal User user) {
        uploadSessionService.deleteUploadSession(id, user);
        return ResponseEntity.noContent().build();
    }


    /**
     * Payload used to initialize an upload session.
     *
     * @param filename  the name of the file (required, must not be blank)
     * @param mediaType the media type of the file (required)
     * @param totalSize the total size of the file in bytes (required, must be
     *                  positive)
     * @param checksum  the checksum of the file, used to detect duplicates
     *                  (required, must not be blank)
     * @param parentId  the id of the parent album (optional)
     */
    private record InitUploadSessionRequest(
            @NotBlank(message = "filename is required") String filename,
            @NotNull(message = "media type is required") MediaType mediaType,
            @Positive(message = "total size is required") long totalSize,
            @NotBlank(message = "checksum is required") String checksum,
            UUID parentId) {
    }

    /**
     * Result of the initialization of an upload session.
     *
     * @param fileAlreadyExists true if the file already exists, in which case no
     *                          upload is needed
     * @param url               the URL of the existing media asset if
     *                          {@code fileAlreadyExists}
     *                          is true, otherwise the URL of the new upload session
     */
    private record InitUploadSessionResult(boolean fileAlreadyExists, String url) {
        private static InitUploadSessionResult from(InitUploadResult result) {
            if (result.fileAlreadyExists())
                return new InitUploadSessionResult(true, result.mediaAsset().getUrl());
            return new InitUploadSessionResult(false, result.uploadSession().getUrl());
        }
    }
}
