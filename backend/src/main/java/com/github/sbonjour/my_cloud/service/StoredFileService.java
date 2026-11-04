package com.github.sbonjour.my_cloud.service;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.github.sbonjour.my_cloud.entity.StoredFile;
import com.github.sbonjour.my_cloud.repository.StoredFileRepository;

import lombok.RequiredArgsConstructor;

/**
 * Service managing stored files, the physical files shared by media assets.
 */
@Service
@RequiredArgsConstructor
public class StoredFileService {

    private final StoredFileRepository storedFileRepository;

    /**
     * Saves a stored file.
     *
     * @param sf the stored file
     * @return the saved stored file
     */
    public StoredFile save(StoredFile sf) {
        return storedFileRepository.save(sf);
    }

    /**
     * Finds a stored file by its checksum.
     *
     * @param checksum the checksum of the file
     * @return the stored file, or null if none exists
     */
    public StoredFile findByChecksum(String checksum) {
        return storedFileRepository.findByChecksum(checksum).orElse(null);
    }

    /**
     * Finds a stored file by its id.
     *
     * @param id the id of the stored file
     * @return the stored file, or null if none exists
     */
    public StoredFile findById(UUID id) {
        return storedFileRepository.findById(id).orElse(null);
    }

    /**
     * Deletes a stored file record. The physical file is not deleted.
     *
     * @param sf the stored file
     */
    public void delete(StoredFile sf) {
        storedFileRepository.delete(sf);
    }
}