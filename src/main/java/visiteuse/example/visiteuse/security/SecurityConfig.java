package visiteuse.example.visiteuse.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;

import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtFilter jwtFilter;

    public SecurityConfig(JwtFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public org.springframework.web.filter.CorsFilter corsFilter() {
        return new org.springframework.web.filter.CorsFilter(corsConfigurationSource());
    }
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("Authorization", "Content-Type"));
        config.setAllowCredentials(false);
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/init-admin").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/forgot-password").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/reset-password").permitAll()
                        .requestMatchers(HttpMethod.GET,  "/api/auth/google").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/google").permitAll()

                        .requestMatchers(HttpMethod.GET,    "/api/notifications/**").permitAll()
                        .requestMatchers(HttpMethod.POST,   "/api/notifications/**").permitAll()
                        .requestMatchers(HttpMethod.DELETE, "/api/notifications/**").permitAll()
                        .requestMatchers(HttpMethod.PATCH,  "/api/notifications/**").permitAll()
                        .requestMatchers(HttpMethod.PUT,    "/api/notifications/**").permitAll()

                        .requestMatchers(HttpMethod.POST,   "/api/images/upload").permitAll()
                        .requestMatchers(HttpMethod.POST,   "/api/images/upload/manual").permitAll()
                        .requestMatchers(HttpMethod.GET,    "/api/images/**").permitAll()
                        .requestMatchers(HttpMethod.DELETE, "/api/images/**").hasAnyRole("USER", "ADMIN")
                        .requestMatchers(HttpMethod.PUT,    "/api/images/**").hasAnyRole("USER", "ADMIN")
                        .requestMatchers(HttpMethod.POST,   "/api/images/download/**").hasAnyRole("USER", "ADMIN")
                        .requestMatchers(HttpMethod.GET,    "/api/pi/session-active").permitAll()
                        .requestMatchers(HttpMethod.POST,   "/api/pi/session-active/**").permitAll()
                        .requestMatchers(HttpMethod.DELETE, "/api/pi/session-active").permitAll()

                        .requestMatchers("/test").permitAll()

                        .requestMatchers(HttpMethod.POST, "/api/auth/sessions/start").hasAnyRole("USER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/auth/sessions/stop/**").hasAnyRole("USER", "ADMIN")
                        .requestMatchers(HttpMethod.GET,  "/api/auth/sessions/**").hasAnyRole("USER", "ADMIN")

                        .requestMatchers(HttpMethod.POST, "/api/defects/from-camera").permitAll()
                        .requestMatchers(HttpMethod.GET,  "/api/defects/**").hasAnyRole("USER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/defects/calculate").hasAnyRole("USER", "ADMIN")

                        .requestMatchers("/api/auth/users/**").hasRole("ADMIN")
                        .requestMatchers("/api/reports/**").hasAnyRole("USER", "ADMIN")

                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}