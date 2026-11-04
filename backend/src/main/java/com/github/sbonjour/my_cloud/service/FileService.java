package com.github.sbonjour.my_cloud.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.github.sbonjour.my_cloud.FileType;
import com.github.sbonjour.my_cloud.exception.InternalServerErrorException;
import com.github.sbonjour.my_cloud.exception.InvalidFileTypeException;

import lombok.extern.slf4j.Slf4j;

/**
 * Service providing file-related utilities: checksum computation, file type
 * detection, and low-level operations on files stored on disk.
 */
@Slf4j
@Service
public class FileService {

    /**
     * Computes the SHA-256 checksum of the file at the given path.
     *
     * @param path the path of the file
     * @return the checksum as a lowercase hexadecimal string
     * @throws IOException if the file cannot be read
     */
    public String calculateChecksum(Path path) throws IOException {
        try (InputStream is = Files.newInputStream(path)) {
            return calculateChecksum(is);
        }
    }

    /**
     * Computes the SHA-256 checksum of the data read from the given stream.
     * The stream is read until its end but is not closed by this method.
     *
     * @param is the stream to read
     * @return the checksum as a lowercase hexadecimal string
     * @throws IOException if the stream cannot be read
     */
    public String calculateChecksum(InputStream is) throws IOException {
        MessageDigest digest = newSha256();
        byte[] buffer = new byte[65536];
        int bytesRead;
        while ((bytesRead = is.read(buffer)) != -1) {
            digest.update(buffer, 0, bytesRead);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    /**
     * Computes the SHA-256 checksum of an uploaded file.
     *
     * @param file the uploaded file
     * @return the checksum as a lowercase hexadecimal string
     * @throws InternalServerErrorException if the file cannot be read
     */
    public String calculateChecksum(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            return calculateChecksum(is);
        } catch (IOException e) {
            throw new InternalServerErrorException("Error accessing the file");
        }
    }

    /**
     * Creates a SHA-256 message digest.
     *
     * @return a new MessageDigest instance
     * @throws IllegalStateException if SHA-256 is not available (should never
     *                               happen,
     *                               as every Java platform must support it)
     */
    private MessageDigest newSha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is guaranteed to be available on every Java platform
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    /**
     * Determines the file type from a content type (MIME type).
     * Only images and videos are supported.
     *
     * @param contentType the content type, for example {@code image/jpeg}
     * @return {@link FileType#IMAGE} if the content type starts with
     *         {@code image/},
     *         {@link FileType#VIDEO} if it starts with {@code video/}
     * @throws InvalidFileTypeException if the content type is null or not supported
     */
    public FileType getFileType(String contentType) {
        if (contentType == null)
            throw new InvalidFileTypeException("File type is not supported");

        if (contentType.startsWith("image/"))
            return FileType.IMAGE;
        if (contentType.startsWith("video/"))
            return FileType.VIDEO;
        throw new InvalidFileTypeException("File type is not supported");
    }

    /**
     * Writes a chunk of data into a file at the given position.
     * The file is created if it does not exist yet. Bytes outside the written
     * range are left untouched, so chunks can be written in any order.
     *
     * @param file         the uploaded chunk
     * @param position     the offset in bytes where the chunk must be written
     * @param tempFilePath the path of the temporary file being assembled
     * @throws InternalServerErrorException if the chunk cannot be written
     */
    public void writeChunk(MultipartFile file, long position, Path tempFilePath) {
        try (FileChannel channel = FileChannel.open(tempFilePath, StandardOpenOption.CREATE,
                StandardOpenOption.WRITE)) {
            ByteBuffer byteBuffer = ByteBuffer.wrap(file.getBytes());
            long pos = position;
            while (byteBuffer.hasRemaining())
                pos += channel.write(byteBuffer, pos);
        } catch (IOException e) {
            log.error("Error writing chunk at position {} in {}", position, tempFilePath, e);
            throw new InternalServerErrorException("Error writing the file chunk");
        }
    }

    /**
     * Moves a file to the target path.
     * If a file already exists at the target path, the source file is deleted
     * and the existing target is kept as is (the contents are assumed identical,
     * since files are identified by their checksum).
     *
     * @param filePath the path of the file to move
     * @param target   the destination path
     * @throws InternalServerErrorException if the file cannot be moved
     */
    public void renameFile(Path filePath, Path target) {
        try {
            Files.move(filePath, target);
        } catch (FileAlreadyExistsException e) {
            // the target already exists (same content, same checksum): keep it
            deleteFile(filePath);
        } catch (IOException e) {
            throw new InternalServerErrorException(
                    "An error occurred while moving the file: " + filePath + " to: " + target);
        }
    }

    /**
     * Deletes the file at the given path if it exists.
     * Errors are logged but not propagated: this method never throws if the
     * deletion fails.
     *
     * @param of the path of the file to delete
     */
    public void deleteFile(Path of) {
        try {
            Files.deleteIfExists(of);
        } catch (IOException e) {
            log.warn("Error deleting the file {}", of, e);
        }
    }
}