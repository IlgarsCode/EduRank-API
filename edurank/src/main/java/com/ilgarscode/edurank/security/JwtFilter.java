package com.ilgarscode.edurank.security;

import com.ilgarscode.edurank.entity.Student;
import com.ilgarscode.edurank.repository.StudentRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Component
public class JwtFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final StudentRepository studentRepository;
    private final JsonErrorWriter errorWriter;

    public JwtFilter(
            JwtService jwtService,
            StudentRepository studentRepository,
            JsonErrorWriter errorWriter
    ) {
        this.jwtService = jwtService;
        this.studentRepository = studentRepository;
        this.errorWriter = errorWriter;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();

        return path.startsWith("/api/auth/")
                || path.equals("/api/students/register");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            // No token: Spring Security decides (401 for protected routes).
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(BEARER_PREFIX.length());

        Optional<Student> user;

        try {
            String studentId = jwtService.extractStudentId(token);
            user = studentRepository.findById(studentId);
        } catch (JwtException | IllegalArgumentException e) {
            errorWriter.write(request, response, HttpStatus.UNAUTHORIZED,
                    "Token etibarsızdır və ya vaxtı bitib");
            return;
        }

        if (user.isEmpty() || user.get().getRole() == null) {
            errorWriter.write(request, response, HttpStatus.UNAUTHORIZED,
                    "İstifadəçi mövcud deyil");
            return;
        }

        // The role is taken from the database, not from the token, so a
        // changed or removed account takes effect immediately.
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        user.get().getId(),
                        null,
                        List.of(new SimpleGrantedAuthority(
                                "ROLE_" + user.get().getRole().name()))
                );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        filterChain.doFilter(request, response);
    }
}
