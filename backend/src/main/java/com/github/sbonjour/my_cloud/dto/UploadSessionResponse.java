package com.github.sbonjour.my_cloud.dto;

import java.util.Comparator;
import java.util.List;

import com.github.sbonjour.my_cloud.entity.UploadSession;
import com.github.sbonjour.my_cloud.entity.UploadSession.BytesRange;
import com.github.sbonjour.my_cloud.entity.UploadSession.UploadSessionStatus;

/**
 * State of an upload session.
 *
 * @param status         the status of the session
 * @param totalSize      the total size of the file in bytes
 * @param uploadedSize   the number of bytes already uploaded
 * @param uploadedRanges the byte ranges already received, sorted by start
 *                       offset
 */
public record UploadSessionResponse(
        UploadSessionStatus status,
        long totalSize,
        long uploadedSize,
        List<BytesRange> uploadedRanges) {

    /**
     * Builds an UploadSessionResponse from an upload session.
     * The uploaded ranges are sorted by start offset.
     *
     * @param us the upload session entity
     * @return the representation of the upload session
     */
    public static UploadSessionResponse from(UploadSession us) {
        List<BytesRange> bytesRanges = us.getUploadedRanges().stream()
                .sorted(Comparator.comparingLong(BytesRange::byteStart)).toList();
        return new UploadSessionResponse(us.getStatus(), us.getTotalSize(), us.getUploadedSize(), bytesRanges);
    }
}