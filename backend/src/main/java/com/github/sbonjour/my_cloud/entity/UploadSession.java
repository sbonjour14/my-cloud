package com.github.sbonjour.my_cloud.entity;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.github.sbonjour.my_cloud.FileType;

import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.*;

/**
 * An in-progress chunked upload of a file.
 * The file is assembled in a temporary file as chunks arrive, and the byte
 * ranges already received are tracked so an interrupted upload can be resumed.
 */
@Entity
@Table(name = "upload_sessions")
@Getter
@Setter
@Builder
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@NoArgsConstructor
public class UploadSession {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Setter(AccessLevel.NONE)
    UUID id;

    @Column(nullable = false)
    String filename;

    /** Path of the temporary file the chunks are written to. */
    @Column(nullable = false)
    String tempFilePath;

    @Column(nullable = false)
    String mediaType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    FileType fileType;

    @Column(nullable = false)
    long totalSize;

    /** Number of bytes received so far. */
    @Column(nullable = false)
    long uploadedSize;

    /** Id of the album the file will be added to, or null for the root album. */
    @Column(nullable = true)
    UUID parentId;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    UploadSessionStatus status = UploadSessionStatus.UPLOADING;

    /** Byte ranges already received (start and end are both inclusive). */
    @ElementCollection
    Set<BytesRange> uploadedRanges;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(foreignKeyDefinition = "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE"))
    User user;

    String checksum;

    /** Status of an upload session. */
    public enum UploadSessionStatus {
        /** All the bytes have been received. */
        COMPLETE,
        /** The upload is in progress. */
        UPLOADING,
        /** The upload was interrupted by a write error and can be resumed. */
        PAUSED
    }

    /**
     * A range of bytes of the file.
     *
     * @param byteStart the first byte of the range (inclusive)
     * @param byteEnd   the last byte of the range (inclusive)
     */
    @Embeddable
    public record BytesRange(long byteStart, long byteEnd) {
    }

    /**
     * Checks whether the whole file has been received, that is, whether the
     * ranges cover every byte from 0 to {@code totalSize - 1} without gaps.
     *
     * @return true if the upload is complete
     */
    public boolean isComplete() {
        List<BytesRange> ranges = uploadedRanges.stream().sorted(Comparator.comparingLong(BytesRange::byteStart))
                .toList();
        long currentPosition = 0L;
        for (int i = 0; i < ranges.size(); i++) {
            if (ranges.get(i).byteStart != currentPosition)
                return false;

            currentPosition = ranges.get(i).byteEnd + 1L;
        }
        return currentPosition == totalSize;
    }

    /**
     * Checks that a range is valid for this file: it starts at 0 or later and
     * ends before {@code totalSize}.
     *
     * @param start the first byte (inclusive)
     * @param end   the last byte (inclusive)
     * @return true if the range is valid
     */
    public boolean isRangeValid(long start, long end) {
        return start >= 0L && start <= end && end < totalSize;
    }

    /**
     * Checks that a range is valid for this file.
     *
     * @param range the range to check
     * @return true if the range is valid
     * @see #isRangeValid(long, long)
     */
    public boolean isRangeValid(BytesRange range) {
        return isRangeValid(range.byteStart, range.byteEnd);
    }

    /**
     * Checks whether a range overlaps a range already received.
     *
     * @param start the first byte (inclusive)
     * @param end   the last byte (inclusive)
     * @return true if at least one byte is already received
     */
    public boolean hasOverlapWith(long start, long end) {
        return uploadedRanges.stream().anyMatch(range -> start <= range.byteEnd && end >= range.byteStart);
    }

    /**
     * Checks whether a range overlaps a range already received.
     *
     * @param range the range to check
     * @return true if at least one byte is already received
     * @see #hasOverlapWith(long, long)
     */
    public boolean hasOverlapWith(BytesRange range) {
        return hasOverlapWith(range.byteStart, range.byteEnd);
    }

    /**
     * Adds a number of bytes to the size received so far.
     *
     * @param size the number of bytes to add
     */
    public void addUploadedSize(long size) {
        setUploadedSize(uploadedSize + size);
    }

    /**
     * Adds a range only if it does not overlap a range already received.
     *
     * @param start the first byte (inclusive)
     * @param end   the last byte (inclusive)
     * @return true if the range has been added, false if it overlaps
     */
    public boolean addRangeSafe(long start, long end) {
        if (hasOverlapWith(start, end))
            return false;
        uploadedRanges.add(new BytesRange(start, end));
        return true;
    }

    /**
     * Adds a range without checking for overlaps.
     *
     * @param start the first byte (inclusive)
     * @param end   the last byte (inclusive)
     */
    public void addRange(long start, long end) {
        uploadedRanges.add(new BytesRange(start, end));
    }

    /**
     * Returns the URL of this upload session.
     *
     * @return the relative URL
     */
    public String getUrl() {
        return "/upload-sessions/" + id;
    }

    /**
     * Returns the path of the temporary file the chunks are written to.
     *
     * @return the temporary file path
     */
    public Path getTempFilePath() {
        return Path.of(tempFilePath);
    }
}