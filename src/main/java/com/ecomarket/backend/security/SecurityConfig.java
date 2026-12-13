package com.ecomarket.backend.security;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.ecomarket.backend.dto.ErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * Reglas de acceso de la API (sin sesiones: cada petición trae su token JWT).
 * <ul>
 * <li>Público: GET de productos y categorías, /auth, /health y Swagger.</li>
 * <li>CLIENTE: crear compras y ver sus propias boletas.</li>
 * <li>VENDEDOR: ver la lista y el detalle de boletas.</li>
 * <li>ADMIN: todo.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

        static final String ORIGEN_FRONTEND = "http://localhost:5173";

        private final JwtAuthFilter jwtAuthFilter;
        private final ObjectMapper objectMapper;

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
                http
                                .csrf(AbstractHttpConfigurer::disable)
                                .cors(Customizer.withDefaults())// CORS: solo el frontend de Vite puede llamar a la API
                                                                // desde el navegador
                                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                .httpBasic(AbstractHttpConfigurer::disable)
                                .formLogin(AbstractHttpConfigurer::disable)
                                .authorizeHttpRequests(auth -> auth
                                                // Público
                                                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                                                .requestMatchers(HttpMethod.POST, "/api/v1/auth/refresh").authenticated()
                                                .requestMatchers("/api/v1/auth/**", "/api/v1/health", "/error")
                                                .permitAll()
                                                .requestMatchers("/swagger-ui.html", "/swagger-ui/**",
                                                                "/v3/api-docs/**")
                                                .permitAll()
                                                .requestMatchers(HttpMethod.GET, "/api/v1/productos/**",
                                                                "/api/v1/categorias/**")
                                                .permitAll()
                                                // Boletas
                                                .requestMatchers(HttpMethod.POST, "/api/v1/boletas")
                                                .hasAnyRole("CLIENTE", "ADMIN")
                                                .requestMatchers(HttpMethod.GET, "/api/v1/boletas/mis-boletas")
                                                .hasAnyRole("CLIENTE", "ADMIN")
                                                .requestMatchers(HttpMethod.GET, "/api/v1/boletas", "/api/v1/boletas/*")
                                                .hasAnyRole("VENDEDOR", "ADMIN")
                                                // Escritura del catálogo y administración de usuarios: solo ADMIN
                                                .requestMatchers("/api/v1/productos/**", "/api/v1/categorias/**",
                                                                "/api/v1/usuarios/**",
                                                                "/api/v1/boletas/**")
                                                .hasRole("ADMIN")
                                                // Todo lo demás requiere estar autenticado
                                                .anyRequest().authenticated())
                                .exceptionHandling(e -> e
                                                .authenticationEntryPoint((request, response, ex) -> escribirError(
                                                                request, response,
                                                                HttpStatus.UNAUTHORIZED,
                                                                "Debes iniciar sesión (token ausente, inválido o expirado)"))
                                                .accessDeniedHandler((request, response, ex) -> escribirError(request,
                                                                response,
                                                                HttpStatus.FORBIDDEN,
                                                                "No tienes permiso para realizar esta acción")))
                                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
                return http.build();
        }

        /**
         * El filtro JWT solo debe correr dentro de la cadena de seguridad, no también
         * como filtro general.
         */
        @Bean
        public FilterRegistrationBean<JwtAuthFilter> registroJwtAuthFilter(JwtAuthFilter filtro) {
                FilterRegistrationBean<JwtAuthFilter> registro = new FilterRegistrationBean<>(filtro);
                registro.setEnabled(false);
                return registro;
        }

        /** CORS: solo el frontend de Vite puede llamar a la API desde el navegador. */
        @Bean
        public CorsConfigurationSource corsConfigurationSource() {
                CorsConfiguration config = new CorsConfiguration();
                config.setAllowedOrigins(List.of(ORIGEN_FRONTEND));
                config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
                config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
                source.registerCorsConfiguration("/api/**", config);
                return source;
        }

        /**
         * Escribe los errores 401 y 403 con el mismo formato JSON que el resto de la
         * API.
         */
        private void escribirError(HttpServletRequest request, HttpServletResponse response, HttpStatus status,
                        String mensaje) throws IOException {
                response.setStatus(status.value());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.setCharacterEncoding("UTF-8");
                ErrorResponse error = new ErrorResponse(Instant.now(), status.value(), status.getReasonPhrase(),
                                mensaje,
                                request.getRequestURI(), null);
                objectMapper.writeValue(response.getOutputStream(), error);
        }
}
