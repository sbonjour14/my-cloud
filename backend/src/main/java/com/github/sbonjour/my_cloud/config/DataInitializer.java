package com.github.sbonjour.my_cloud.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.User;
import com.github.sbonjour.my_cloud.entity.User.Role;
import com.github.sbonjour.my_cloud.repository.AlbumRepository;
import com.github.sbonjour.my_cloud.repository.UserRepository;

@Configuration
public class DataInitializer {
    @Value("${root.email}")
    private String rootEmail;
    @Value("${root.displayName}")
    private String rootDisplayName;
    @Value("${root.password}")
    private String rootPassword;

    private String rootAlbum = "_ROOT_";

    @Bean
    CommandLineRunner initUsers(UserRepository userRepository, AlbumRepository albumRepository,
            PasswordEncoder passwordEncoder) {
        return args -> {
            if (userRepository.findByEmail(rootEmail).isEmpty()) {
                User root = User.builder()
                        .displayName(rootDisplayName)
                        .email(rootEmail)
                        .password(passwordEncoder.encode(rootPassword))
                        .role(Role.ADMIN)
                        .build();

                userRepository.save(root);
                if (albumRepository.findByNameAndOwner(rootAlbum, root).isEmpty()) {
                    Album album = Album.builder()
                            .name(rootAlbum)
                            .owner(root)
                            .build();

                    albumRepository.save(album);
                }
            }
            System.out.println("Root user added !");
        };
    }

}
