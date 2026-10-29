package com.github.sbonjour.my_cloud.service;

import java.util.UUID;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.github.sbonjour.my_cloud.FileType;
import com.github.sbonjour.my_cloud.config.RabbitMQConfig;
import com.github.sbonjour.my_cloud.entity.MediaAsset;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ThumbnailService {
    private final RabbitTemplate rabbitTemplate;

    public void generateThumbnail(MediaAsset ma) {
        if (ma.getStoredFile().isHasThumbnail())
            return;

        ThumbnailMessage msg = new ThumbnailMessage(
                ma.getId(),
                ma.getStoredFile().getStoragePath().toString(),
                ma.getFileType());

        publishAfterCommit(() -> rabbitTemplate.convertAndSend(RabbitMQConfig.THUMBNAIL_QUEUE, msg));
    }

    private void publishAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run(); // pas de transaction : on publie directement
        }
    }

    public record ThumbnailMessage(UUID mediaAssetId, String storagePath, FileType fileType) {
    }
}
