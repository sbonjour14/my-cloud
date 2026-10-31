package com.github.sbonjour.my_cloud.config;

import com.github.sbonjour.my_cloud.security.InternalSecretFilter;
import com.github.sbonjour.my_cloud.security.JwtAuthenticationFilter;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;


@Configuration
@EnableWebSecurity 
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final InternalSecretFilter internalSecretFilter;

    /**
     * Provides the password encoder used for hashing and verifying
     * passwords during registration and login. BCrypt includes automatic
     * salting and a configurable cost factor, making it resistant to
     * brute-force attacks.
     *
     * @return a BCryptPasswordEncoder instance
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Configures the application's security filter chain.
     *
     * Authentication is stateless (JWT-based, no server-side session),
     * so CSRF is disabled and no session is created. Authentication
     * endpoints (/auth/**) and the error page (/error) are public;
     * everything else requires an authenticated user via JwtAuthenticationFilter,
     * which runs before the standard UsernamePasswordAuthenticationFilter.
     *
     * @param http the HTTP security builder provided by Spring Security
     * @return the built security filter chain
     * @throws Exception if the configuration fails to build
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/auth/logout")
                        .authenticated()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/auth/**").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, authException) -> response
                                .sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized"))
                        .accessDeniedHandler((request, response, accessDeniedException) -> response
                                .sendError(HttpServletResponse.SC_FORBIDDEN, "Forbidden")))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(internalSecretFilter, JwtAuthenticationFilter.class);

        return http.build();
    }

    /**
     * Prevents Spring Boot from registering {@link JwtAuthenticationFilter} as a
     * global servlet filter. The filter must only run inside the Spring Security
     * filter chain, where it is added explicitly.
     *
     * @param filter the JWT authentication filter
     * @return a disabled registration for the filter
     */
    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterRegistration(JwtAuthenticationFilter filter) {
            FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
            registration.setEnabled(false);
            return registration;
    }

    /**
     * Prevents Spring Boot from registering {@link InternalSecretFilter} as a
     * global servlet filter. The filter must only run inside the Spring Security
     * filter chain, where it is added explicitly.
     *
     * @param filter the internal secret filter
     * @return a disabled registration for the filter
     */
    @Bean
    public FilterRegistrationBean<InternalSecretFilter> internalSecretFilterRegistration(InternalSecretFilter filter) {
            FilterRegistrationBean<InternalSecretFilter> registration = new FilterRegistrationBean<>(filter);
            registration.setEnabled(false);
            return registration;
    }
}