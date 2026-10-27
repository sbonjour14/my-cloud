package com.github.sbonjour.my_cloud.service;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.HashSet;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.github.sbonjour.my_cloud.FileType;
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

    @Value("${upload.chunk-size.image:1048576}")
    private long imageChunkSize;

    @Value("${upload.chunk-size.video:10485760}")
    private long videoChunkSize;
    @Value("${file.storage.path:/app/uploads}")
    private String uploadPath;

    public UploadSession findById(UUID id, User user) {
        UploadSession us = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Upload session not found: " + id));
        if (!us.getUser().getId().equals(user.getId()))
            throw new AccessDeniedException("You do not have access to this upload session");
        return us;
    }

    public UploadSession findByChecksumAndUser(String checksum, User user) {
        return repository.findByChecksumAndUser(checksum, user).orElse(null);
    }

    public InitUploadResult init(String filename, MediaType mediaType, FileType fileType, long totalSize,
            String checksum, User user, UUID parentId) {
        
        UploadSession us = findByChecksumAndUser(checksum, user);
        if (us != null)
            return InitUploadResult.from(us);

        StoredFile sf = storedFileService.findByChecksum(checksum);
        if (sf != null) {

            MediaAsset ma = mediaAssetService.findByOwnerAndStoredFile(user, sf);
            if (ma != null)
                return InitUploadResult.from(ma);

            ma = mediaAssetService.createMediaAsset(user, filename, sf, parentId);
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
                .tempFilePath(uploadPath + "/" + checksum + ".tmp")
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

    @Transactional 
    public WriteChunkResult writeChunk(UUID id, MultipartFile file, long start, long end, User user) {
        long fileSize = file.getSize();

        if (end - start + 1 != fileSize)
            throw new InvalidInputException("the chunk size should be equal to " + (end - start + 1));

        UploadSession uploadSession = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("The uploadSession with id: " + id.toString() + " not found"));

        if (!uploadSession.getUser().getId().equals(user.getId()))
            throw new AccessDeniedException("You are not allowed to have access to this resource");

        if (!uploadSession.isRangeValid(start, end))
            throw new RangeNotSatisfiableException(
                    "the range must be between 0 and " + (uploadSession.getTotalSize() - 1));

        long chunkSize = fileService.getFileType(file) == FileType.IMAGE ? imageChunkSize : videoChunkSize;
        boolean isLastChunk = end == uploadSession.getTotalSize() - 1;

        if (fileSize != chunkSize && !isLastChunk)
            setPausedSaveAndThrow(uploadSession,
                    new InvalidInputException("the chunk size shoud be equal to " + chunkSize));

        if (isLastChunk && fileSize > chunkSize)
            setPausedSaveAndThrow(uploadSession,
                    new ConflictException("the chunk size shoud less than or equal to " + chunkSize));

        if (uploadSession.hasOverlapWith(start, end)) {
            setPausedSaveAndThrow(uploadSession, new ConflictException("Chunk overlaps with an existing range"));
        }

        boolean success = fileService.writeChunk(file, start, Path.of(uploadSession.getTempFilePath()));

        if (!success)
            throw new InternalServerErrorException("error while uploading the chunk");

        uploadSession.addRange(start, end);
        uploadSession.addUploadedSize(fileSize);

        if(uploadSession.isComplete()) {
            uploadSession.setStatus(UploadSessionStatus.COMPLETE);
            repository.save(uploadSession);
            try {

                String checksum = fileService.calculateChecksum(Path.of(uploadSession.getTempFilePath()));

                if(!checksum.equals(uploadSession.getChecksum()))
                    throw new ConflictException("The uploaded file does not match the expected checksum, please retry the upload.");
                String storagePath = uploadPath + "/" + checksum;
                fileService.renameFile(Path.of(uploadSession.getTempFilePath()), Path.of(storagePath));

                StoredFile sf = storedFileService.save(StoredFile.builder()
                        .checksum(checksum)
                        .fileType(uploadSession.getFileType())
                        .mediaType(uploadSession.getMediaType())
                        .storagePath(storagePath)
                        .hasThumbnail(false)
                        .sizeBytes(uploadSession.getTotalSize())
                        .build());


                Instant taken_at = metadataService.extractTakenAt(Path.of(storagePath), uploadSession.getMediaType(), uploadSession.getFilename());

                MediaAsset mediaAsset = mediaAssetService.createMediaAsset(user, uploadSession.getFilename(), sf, taken_at, uploadSession.getParentId());
                repository.deleteById(id);
                return WriteChunkResult.from(mediaAsset);

            } catch (IOException e) {
                throw new InternalServerErrorException("An error occured while saving the file");
            }
        }
        return WriteChunkResult.from(repository.save(uploadSession));
    }

    public UploadSession getUploadSession(UUID id) {
        return null;
    }

    public record InitUploadResult(boolean fileAlreadyExists, UploadSession uploadSession, MediaAsset mediaAsset) {
        private static InitUploadResult from(MediaAsset ma) {
            return new InitUploadResult(true, null, ma);
        }

        protected static InitUploadResult from(UploadSession us) {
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

}
