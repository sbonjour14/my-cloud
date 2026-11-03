package com.github.sbonjour.my_cloud.service;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.HashSet;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.github.sbonjour.my_cloud.FileType;
import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.MediaAsset;
import com.github.sbonjour.my_cloud.entity.StoredFile;
import com.github.sbonjour.my_cloud.entity.UploadSession;
import com.github.sbonjour.my_cloud.entity.User;
import com.github.sbonjour.my_cloud.entity.UploadSession.BytesRange;
import com.github.sbonjour.my_cloud.entity.UploadSession.UploadSessionStatus;
import com.github.sbonjour.my_cloud.exception.ConflictException;
import com.github.sbonjour.my_cloud.exception.InternalServerErrorException;
import com.github.sbonjour.my_cloud.exception.InvalidInputException;
import com.github.sbonjour.my_cloud.exception.NotFoundException;
import com.github.sbonjour.my_cloud.exception.RangeNotSatisfiableException;
import com.github.sbonjour.my_cloud.repository.UploadSessionRepository;

import lombok.RequiredArgsConstructor;

/**
 * Service managing chunked uploads: opens upload sessions, receives chunks,
 * and creates the media asset once the file is complete.
 * Files already known by their checksum are not uploaded again.
 */
@Service
@RequiredArgsConstructor
public class UploadSessionService {

    private final UploadSessionRepository repository;
    private final MediaAssetService mediaAssetService;
    private final StoredFileService storedFileService;
    private final FileService fileService;
    private final MetadataService metadataService;
    private final AlbumItemService albumItemService;
    private final AlbumService albumService;

    @Value("${upload.chunk-size.image:1048576}")
    private long imageChunkSize;

    @Value("${upload.chunk-size.video:10485760}")
    private long videoChunkSize;
    @Value("${file.storage.path:/app/uploads}")
    private String uploadPath;

    /**
     * Finds an upload session of a user.
     *
     * @param id   the id of the upload session
     * @param user the owner of the session
     * @return the upload session
     * @throws NotFoundException if it does not exist or does not belong to the user
     */
    public UploadSession getByIdAndUser(UUID id, User user) {
        UploadSession us = repository.findByIdAndUser(id, user)
                .orElseThrow(() -> new NotFoundException("Upload session not found: " + id));
        return us;
    }

    /**
     * Starts an upload, or skips it if the file is already known.
     * <ul>
     * <li>If the user already has an upload session for this checksum, it is
     * returned.</li>
     * <li>If the file is already stored, no upload is needed: the existing media
     * asset is added to the album, or a new one is created for the user.</li>
     * <li>Otherwise, a new upload session is created.</li>
     * </ul>
     *
     * @param filename  the original name of the file
     * @param mediaType the media type of the file
     * @param fileType  the type of the file
     * @param totalSize the total size of the file in bytes
     * @param checksum  the SHA-256 checksum of the file
     * @param user      the owner
     * @param parentId  the id of the album to add the file to, or null for the root
     *                  album
     * @return the existing media asset, or the upload session to send the chunks to
     * @throws NotFoundException if the album does not exist
     * @throws ConflictException if the media asset is already in the album
     */
    public InitUploadResult init(String filename, MediaType mediaType, FileType fileType, long totalSize,
            String checksum, User user, UUID parentId) {

        Album parent = albumService.getAlbum(parentId, user);

        Optional<UploadSession> us = repository.findByChecksumAndUser(checksum, user);
        if (us.isPresent())
            return InitUploadResult.from(us.get());

        StoredFile sf = storedFileService.findByChecksum(checksum);
        if (sf != null) {
            MediaAsset ma = mediaAssetService.getByOwnerAndStoredFile(user, sf);
            if (ma != null) {
                if (albumItemService.isMediaAssetInAlbum(parent, ma)) {
                    throw new ConflictException("Can not add a media in the same album twice");
                }
                albumItemService.addMediaAssetInAlbum(parent, ma);
                return InitUploadResult.from(ma);
            }
            Instant takenAt = metadataService.extractTakenAt(sf.getStoragePath(), sf.getMediaType(), filename);
            ma = mediaAssetService.createMediaAsset(user, filename, sf, takenAt, parent);
            return InitUploadResult.from(ma);
        }

        UploadSession uploadSession = UploadSession.builder()
                .filename(filename)
                .mediaType(mediaType.toString())
                .fileType(fileType)
                .totalSize(totalSize)
                .checksum(checksum)
                .user(user)
                .uploadedRanges(new HashSet<BytesRange>())
                .tempFilePath(Path.of(uploadPath, checksum + ".tmp").toString())
                .parentId(parentId)
                .build();
        repository.save(uploadSession);

        return InitUploadResult.from(uploadSession);
    }

    /**
     * Sets an upload session to {@code PAUSED}, saves it, then throws the given
     * exception.
     *
     * @param us        the upload session
     * @param exception the exception to throw
     */
    private void setPausedSaveAndThrow(UploadSession us, RuntimeException exception) {
        us.setStatus(UploadSessionStatus.PAUSED);
        repository.save(us);
        throw exception;
    }

    /**
     * Writes a chunk into an upload session.
     * If the file is complete after this chunk, the upload is finalized and the
     * media asset is created. If the session was already complete, it is finalized
     * again.
     * The session is set to {@code PAUSED} if the chunk cannot be written.
     *
     * @param id    the id of the upload session
     * @param file  the chunk
     * @param start the first byte of the chunk (inclusive)
     * @param end   the last byte of the chunk (inclusive)
     * @param user  the owner of the session
     * @return the updated session if more chunks are expected, or the created media
     *         asset
     * @throws NotFoundException            if the session does not exist
     * @throws InvalidInputException        if the chunk has an unexpected size
     * @throws RangeNotSatisfiableException if the range is outside the file
     * @throws ConflictException            if the chunk overlaps a range already
     *                                      received
     * @throws InternalServerErrorException if the chunk cannot be written
     */
    public WriteChunkResult writeChunk(UUID id, MultipartFile file, long start, long end, User user) {
        long fileSize = file.getSize();
        UploadSession uploadSession = getByIdAndUser(id, user);

        if (uploadSession.isComplete())
            return finalizeUpload(uploadSession, user);

        validateChunk(uploadSession, fileSize, start, end);

        try {
            fileService.writeChunk(file, start, uploadSession.getTempFilePath());
        } catch (InternalServerErrorException e) {
            setPausedSaveAndThrow(uploadSession, e);
        }

        uploadSession.addRange(start, end);
        uploadSession.addUploadedSize(fileSize);

        if (uploadSession.isComplete()) {
            return finalizeUpload(uploadSession, user);
        }
        return WriteChunkResult.from(repository.save(uploadSession));
    }

    /**
     * Result of {@link #init}.
     *
     * @param fileAlreadyExists true if no upload is needed
     * @param uploadSession     the upload session, null if the file already exists
     * @param mediaAsset        the media asset, null if an upload is needed
     */
    public record InitUploadResult(boolean fileAlreadyExists, UploadSession uploadSession, MediaAsset mediaAsset) {
        private static InitUploadResult from(MediaAsset ma) {
            return new InitUploadResult(true, null, ma);
        }

        private static InitUploadResult from(UploadSession us) {
            return new InitUploadResult(false, us, null);
        }
    }

    /**
     * Result of {@link #writeChunk}.
     *
     * @param uploadSession the session if more chunks are expected, otherwise null
     * @param mediaAsset    the created media asset if the upload is complete,
     *                      otherwise null
     */
    public record WriteChunkResult(UploadSession uploadSession, MediaAsset mediaAsset) {
        static WriteChunkResult from(UploadSession us) {
            return new WriteChunkResult(us, null);
        }

        static WriteChunkResult from(MediaAsset ma) {
            return new WriteChunkResult(null, ma);
        }
    }

    /**
     * Returns the expected chunk size for a file type.
     *
     * @param type the file type
     * @return the chunk size in bytes
     */

    private long expectedChunkSize(FileType type) {
        return type.equals(FileType.IMAGE) ? imageChunkSize : videoChunkSize;
    }

    /**
     * Checks that a chunk is consistent with its range and with the session.
     * Every chunk must have the expected size, except the last one, which can be
     * smaller.
     * The session is set to {@code PAUSED} on overlap or wrong chunk size.
     *
     * @param uploadSession the upload session
     * @param fileSize      the size of the chunk in bytes
     * @param start         the first byte of the chunk (inclusive)
     * @param end           the last byte of the chunk (inclusive)
     * @throws InvalidInputException        if the chunk size does not match the
     *                                      range or the expected size
     * @throws RangeNotSatisfiableException if the range is outside the file
     * @throws ConflictException            if the chunk overlaps a range already
     *                                      received, or the last chunk is too large
     */
    private void validateChunk(UploadSession uploadSession, long fileSize, long start, long end) {

        if (end - start + 1 != fileSize)
            throw new InvalidInputException("the chunk size should be equal to " + (end - start + 1));

        if (!uploadSession.isRangeValid(start, end))
            throw new RangeNotSatisfiableException(
                    "the range must be between 0 and " + (uploadSession.getTotalSize() - 1));

        if (uploadSession.hasOverlapWith(start, end)) {
            setPausedSaveAndThrow(uploadSession, new ConflictException("Chunk overlaps with an existing range"));
        }

        long chunkSize = expectedChunkSize(uploadSession.getFileType());

        boolean isLastChunk = end == uploadSession.getTotalSize() - 1;

        if (fileSize != chunkSize && !isLastChunk)
            setPausedSaveAndThrow(uploadSession,
                    new InvalidInputException("the chunk size shoud be equal to " + chunkSize));

        if (isLastChunk && fileSize > chunkSize)
            setPausedSaveAndThrow(uploadSession,
                    new ConflictException("the chunk size shoud less than or equal to " + chunkSize));
    }

    /**
     * Finishes an upload once every byte has been received.
     * Verifies the checksum, moves the file to its final location, creates the
     * stored file and the media asset, then deletes the session.
     * If the checksum does not match, the session is deleted and the client must
     * restart.
     *
     * @param uploadSession the complete upload session
     * @param user          the owner
     * @return the created media asset
     * @throws ConflictException            if the checksum does not match
     * @throws InternalServerErrorException if the file cannot be read or moved
     */
    private WriteChunkResult finalizeUpload(UploadSession uploadSession, User user) {
        try {

            String checksum = fileService.calculateChecksum(uploadSession.getTempFilePath());

            if (!checksum.equals(uploadSession.getChecksum())) {
                repository.deleteById(uploadSession.getId());
                throw new ConflictException(
                        "The uploaded file does not match the expected checksum, please retry the upload.");
            }

            Path storagePath = Path.of(uploadPath, checksum);
            fileService.renameFile(uploadSession.getTempFilePath(), storagePath);

            StoredFile sf = storedFileService.save(StoredFile.builder()
                    .checksum(checksum)
                    .fileType(uploadSession.getFileType())
                    .mediaType(uploadSession.getMediaType())
                    .storagePath(storagePath.toString())
                    .hasThumbnail(false)
                    .sizeBytes(uploadSession.getTotalSize())
                    .build());

            Instant takenAt = metadataService.extractTakenAt(storagePath, uploadSession.getMediaType(),
                    uploadSession.getFilename());

            Album parent = albumService.getAlbum(uploadSession.getParentId(), user);

            MediaAsset mediaAsset = mediaAssetService.createMediaAsset(user, uploadSession.getFilename(), sf, takenAt,
                    parent);

            repository.deleteById(uploadSession.getId());
            return WriteChunkResult.from(mediaAsset);

        } catch (IOException e) {
            uploadSession.setStatus(UploadSessionStatus.PAUSED);
            repository.saveAndFlush(uploadSession);
            throw new InternalServerErrorException("An error occured while saving the file");
        }

    }

    /**
     * Deletes an upload session that has not completed yet.
     *
     * The temporary file holding the chunks received so far is removed, then the
     * session itself is deleted. If the session is already complete, nothing is
     * done: the media asset has been created and is not affected.
     *
     * @param id   the UUID of the upload session to delete
     * @param user the user requesting the deletion, who must own the session
     * @throws NotFoundException if no session with this id exists for this user
     */
    public void deleteUploadSession(UUID id, User user) {
        UploadSession us = getByIdAndUser(id, user);
        if(us.getStatus().equals(UploadSessionStatus.COMPLETE))
            return;

        fileService.deleteFile(us.getTempFilePath());
        repository.delete(us);
    }

}
