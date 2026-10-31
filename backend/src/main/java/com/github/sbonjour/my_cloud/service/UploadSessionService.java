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

    public UploadSession getByIdAndUser(UUID id, User user) {
        UploadSession us = repository.findByIdAndUser(id, user)
                .orElseThrow(() -> new NotFoundException("Upload session not found: " + id));
        return us;
    }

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

    private void setPausedSaveAndThrow(UploadSession us, RuntimeException exception) {
        us.setStatus(UploadSessionStatus.PAUSED);
        repository.save(us);
        throw exception;
    }

    public WriteChunkResult writeChunk(UUID id, MultipartFile file, long start, long end, User user) {
        long fileSize = file.getSize();
        UploadSession uploadSession = getByIdAndUser(id, user);

        if (uploadSession.isComplete())
            return finalizeUpload(uploadSession, user);

        validateChunk(uploadSession, fileSize, start, end);

        try {
            fileService.writeChunk(file, start, uploadSession.getTempFilePath());
        } catch (InternalServerErrorException e) {
            uploadSession.setStatus(UploadSessionStatus.PAUSED);
            repository.save(uploadSession);
            throw e;
        }

        uploadSession.addRange(start, end);
        uploadSession.addUploadedSize(fileSize);

        if (uploadSession.isComplete()) {
            return finalizeUpload(uploadSession, user);
        }
        return WriteChunkResult.from(repository.save(uploadSession));
    }

    public record InitUploadResult(boolean fileAlreadyExists, UploadSession uploadSession, MediaAsset mediaAsset) {
        private static InitUploadResult from(MediaAsset ma) {
            return new InitUploadResult(true, null, ma);
        }

        private static InitUploadResult from(UploadSession us) {
            return new InitUploadResult(false, us, null);
        }
    }

    public record WriteChunkResult(UploadSession uploadSession, MediaAsset mediaAsset) {
        static WriteChunkResult from(UploadSession us) {
            return new WriteChunkResult(us, null);
        }
        static WriteChunkResult from(MediaAsset ma) {
            return new WriteChunkResult(null, ma);
        }
    }



    private long expectedChunkSize(FileType type) {
        return type.equals(FileType.IMAGE) ? imageChunkSize : videoChunkSize;
    }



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


    private WriteChunkResult finalizeUpload(UploadSession uploadSession, User user) {
        try {

            String checksum = fileService.calculateChecksum(uploadSession.getTempFilePath());

            if (!checksum.equals(uploadSession.getChecksum())){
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

}
