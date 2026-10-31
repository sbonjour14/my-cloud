package com.github.sbonjour.my_cloud.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Creates the database indexes that cannot be declared with JPA annotations.
 * Runs once at application startup, after the schema has been created.
 */
@Component
@RequiredArgsConstructor
public class IndexInitializer implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    /**
     * Creates a partial unique index guaranteeing that each user has at most one
     * root album (an album without parent). 
     * 
     * The statement is idempotent: it does nothing if the index already exists.
     *
     * @param args the application arguments (not used)
     */
    @Override
    public void run(ApplicationArguments args) {
        jdbcTemplate.execute("""
                CREATE UNIQUE INDEX IF NOT EXISTS uq_album_root_per_owner
                ON albums (owner_id) WHERE parent_id IS NULL
                """);
    }
}