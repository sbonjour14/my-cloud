package com.github.sbonjour.my_cloud.service;

import java.util.UUID;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import com.github.sbonjour.my_cloud.FileType;
import com.github.sbonjour.my_cloud.config.RabbitMQConfig;
import com.github.sbonjour.my_cloud.entity.MediaAsset;
import com.github.sbonjour.my_cloud.util.TransactionUtils;

import lombok.RequiredArgsConstructor;

/**
 * Requests the asynchronous generation of thumbnails through RabbitMQ.
 * A Python worker generates them and calls back
 * {@code /media/{id}/thumbnail-ready}.
 */
@Service
@RequiredArgsConstructor
public class ThumbnailService {
    private final RabbitTemplate rabbitTemplate;

    /**
     * Requests the thumbnail generation of a media asset, unless it already has
     * one.
     * The message is published after the transaction commits, so the media asset
     * exists when the worker calls back.
     *
     * @param ma the media asset
     */

    public void generateThumbnail(MediaAsset ma) {
        if (ma.getStoredFile().isHasThumbnail())
            return;

        ThumbnailMessage msg = new ThumbnailMessage(
                ma.getId(),
                ma.getStoredFile().getStoragePath().toString(),
                ma.getFileType());

        TransactionUtils.runAfterCommit(() -> rabbitTemplate.convertAndSend(RabbitMQConfig.THUMBNAIL_QUEUE, msg));
    }

    /**
     * Message sent to the thumbnail queue.
     *
     * @param mediaAssetId the id of the media asset
     * @param storagePath  the path of the source file
     * @param fileType     the type of the file
     */
    public record ThumbnailMessage(UUID mediaAssetId, String storagePath, FileType fileType) {
    }
}
