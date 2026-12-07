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

    @Value("${root.username}")
    private String rootUsername;
    @Value("${root.password}")
    private String rootPassword;

    @Value("${user.username}")
    private String userUsername;
    @Value("${user.password}")
    private String userPassword;

    /**
     * Creates the administrator user and their root album if no user exists
     * with the configured username. Does nothing otherwise.
     *
     * @param userRepository  the user repository
     * @param albumService    the album service
     * @param passwordEncoder the encoder used to hash the administrator password
     * @return the runner executed once at startup
     */
    @Bean
    CommandLineRunner initUsers(UserRepository userRepository, AlbumService albumService,
            PasswordEncoder passwordEncoder) {
        return args -> {
            if (userRepository.findByUsername(rootUsername).isEmpty()) {

                User admin = userRepository.save(User.builder()
                        .username(rootUsername)
                        .password(passwordEncoder.encode(rootPassword))
                        .role(Role.ADMIN)
                        .build());
                albumService.createRootAlbum(admin);
                log.info("Administrator account created: {}", rootUsername);
            }
            if(userRepository.findByUsername(userUsername).isEmpty()) {
                User user = userRepository.save(User.builder()
                        .username(userUsername)
                        .password(passwordEncoder.encode(userPassword))
                        .role(Role.USER)
                        .build());
                albumService.createRootAlbum(user);
                log.info("Administrator account created: {}", userUsername);

            }

        };
    }
}