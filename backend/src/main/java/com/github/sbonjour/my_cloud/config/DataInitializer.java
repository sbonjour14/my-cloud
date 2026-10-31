package com.github.sbonjour.my_cloud.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.github.sbonjour.my_cloud.entity.User;
import com.github.sbonjour.my_cloud.entity.User.Role;
import com.github.sbonjour.my_cloud.repository.UserRepository;
import com.github.sbonjour.my_cloud.service.AlbumService;

import lombok.extern.slf4j.Slf4j;

/**
 * Initializes the data required at application startup.
 * Creates the administrator account (and its root album) from the
 * {@code root.*} properties if it does not exist yet.
 */
@Slf4j 
@Configuration
public class DataInitializer {

    @Value("${root.email}")
    private String rootEmail;
    @Value("${root.displayName}")
    private String rootDisplayName;
    @Value("${root.password}")
    private String rootPassword;

    /**
     * Creates the administrator user and their root album if no user exists
     * with the configured email. Does nothing otherwise.
     *
     * @param userRepository  the user repository
     * @param albumRepository the album repository
     * @param passwordEncoder the encoder used to hash the administrator password
     * @return the runner executed once at startup
     */
     @Bean
     CommandLineRunner initUsers(UserRepository userRepository, AlbumService albumService,
             PasswordEncoder passwordEncoder) {
         return args -> {
             if (userRepository.findByEmail(rootEmail).isPresent())
                 return;

             User admin = userRepository.save(User.builder()
                     .displayName(rootDisplayName)
                     .email(rootEmail)
                     .password(passwordEncoder.encode(rootPassword))
                     .role(Role.ADMIN)
                     .build());
             albumService.createRootAlbum(admin);
             log.info("Administrator account created: {}", rootEmail);
         };
     }
}