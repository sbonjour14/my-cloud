package com.github.sbonjour.my_cloud.service;

import com.github.sbonjour.my_cloud.dto.UserResponse;
import com.github.sbonjour.my_cloud.entity.Album;
import com.github.sbonjour.my_cloud.entity.User;
import com.github.sbonjour.my_cloud.exception.UsernameAlreadyUsedException;
import com.github.sbonjour.my_cloud.exception.InvalidCredentialsException;
import com.github.sbonjour.my_cloud.exception.InvalidInputException;
import com.github.sbonjour.my_cloud.repository.UserRepository;
import com.github.sbonjour.my_cloud.security.JwtService;
import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service handling user registration and authentication.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AlbumService albumService;

    /**
     * Password must contain at least one digit, one lowercase, one uppercase,
     * one special character (@#$%^&amp;+=.!), and be at least 8 characters long,
     * with no whitespace.
     */
    private static final String PASSWORD_PATTERN = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=.!])(?=\\S+$).{8,}$";

    /**
     * Checks that a password respects the {@link #PASSWORD_PATTERN} rules.
     *
     * @param password the raw password to validate
     * @throws InvalidInputException if the password does not respect the rules
     */
    private void validatePassword(String password) {
        if (!password.matches(PASSWORD_PATTERN)) {
            throw new InvalidInputException(
                    "Password must contain at least one digit, one lowercase, one uppercase, one special character (@#$%^&+=.!), and be at least 8 characters long, with no whitespace.");
        }
    }

    /**
     * Registers a new user.
     * The password is validated and stored encoded, and a root album
     * is created for the user. Everything is done in a single transaction.
     *
     * @param rawPassword the raw password, must respect the password rules
     * @param username the display name of the user
     * @return the public representation of the created user, with the id of their
     *         root album
     * @throws UsernameAlreadyUsedException if the username is already used
     * @throws InvalidInputException     if the password does not respect the rules
     */
    @Transactional
    public UserResponse register(String rawPassword, String username) {
        if (userRepository.findByUsername(username).isPresent()) {
            throw new UsernameAlreadyUsedException("this username address is already used");
        }
        validatePassword(rawPassword);

        User newUser = User.builder()
                .username(username)
                .password(passwordEncoder.encode(rawPassword))
                .build();
        User user;
        
        try {
            user = userRepository.saveAndFlush(newUser);
        } catch (DataIntegrityViolationException e) {
            throw new UsernameAlreadyUsedException("This username is already used");
        }

        Album root = albumService.createRootAlbum(user);
        return UserResponse.fromEntity(user, root);
    }

    /**
     * Authenticates a user and generates a JWT token.
     * The same error is returned whether the username is unknown or the password
     * is wrong, so the response does not reveal which usernames are registered.
     *
     * @param username       the username of the user
     * @param rawPassword the raw password
     * @return the generated JWT token
     * @throws InvalidCredentialsException if the username or the password is invalid
     */
    public String login(String username, String rawPassword) {
        User user = userRepository
                .findByUsername(username)
                .orElseThrow(() -> new InvalidCredentialsException("invalid username or password"));

        if (!passwordEncoder.matches(rawPassword, user.getPassword())) {
            throw new InvalidCredentialsException("invalid username or password");
        }

        return jwtService.generateToken(user);
    }
}