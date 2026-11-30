package com.ecomarket.backend.security;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.ecomarket.backend.repository.UsuarioRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * Lee el encabezado "Authorization: Bearer &lt;token&gt;" de cada petición. Si el token es
 * válido y el usuario sigue existiendo y activo, lo marca como autenticado con su rol.
 * Si no hay token o es inválido, la petición sigue como anónima (y SecurityConfig decide).
 */
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String PREFIJO = "Bearer ";

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String encabezado = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (encabezado != null && encabezado.startsWith(PREFIJO)) {
            jwtService.validar(encabezado.substring(PREFIJO.length()))
                    // Se consulta la base para que un usuario borrado o desactivado pierda el acceso de inmediato.
                    .flatMap(claims -> usuarioRepository.findById(claims.getSubject()))
                    .filter(usuario -> usuario.isActivo())
                    .ifPresent(usuario -> {
                        UsuarioAutenticado principal = new UsuarioAutenticado(usuario.getId(), usuario.getEmail(),
                                usuario.getNombre(), usuario.getRol());
                        var autenticacion = new UsernamePasswordAuthenticationToken(principal, null,
                                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name())));
                        SecurityContextHolder.getContext().setAuthentication(autenticacion);
                    });
        }
        chain.doFilter(request, response);
    }
}
