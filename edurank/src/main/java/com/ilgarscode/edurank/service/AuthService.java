package com.ilgarscode.edurank.service;

import com.ilgarscode.edurank.dto.login.LoginRequestDto;
import com.ilgarscode.edurank.dto.login.LoginResponseDto;
import com.ilgarscode.edurank.entity.AuditAction;
import com.ilgarscode.edurank.entity.Student;
import com.ilgarscode.edurank.exception.UnauthorizedException;
import com.ilgarscode.edurank.repository.StudentRepository;
import com.ilgarscode.edurank.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {

    // Same message for unknown email and wrong password (no account enumeration).
    private static final String INVALID_CREDENTIALS = "Email və ya şifrə yanlışdır";

    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;

    public AuthService(
            StudentRepository studentRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditLogService auditLogService
    ) {
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditLogService = auditLogService;
    }

    public LoginResponseDto login(LoginRequestDto request) {

        Optional<Student> found = studentRepository
                .findByEmailIgnoreCase(request.email().trim());

        if (found.isEmpty() || found.get().getRole() == null) {
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }

        Student student = found.get();

        if (!passwordEncoder.matches(request.password(), student.getPassword())) {
            auditLogService.log(student.getId(), AuditAction.LOGIN_FAILED);
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }

        String role = student.getRole().name();

        String token = jwtService.generateToken(student.getId(), role);

        auditLogService.log(student.getId(), AuditAction.LOGIN_SUCCESS);

        return new LoginResponseDto(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                role
        );
    }
}
