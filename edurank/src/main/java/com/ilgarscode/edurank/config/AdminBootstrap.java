package com.ilgarscode.edurank.config;

import com.ilgarscode.edurank.dto.admin.AdminCreateDto;
import com.ilgarscode.edurank.entity.Role;
import com.ilgarscode.edurank.exception.ApiException;
import com.ilgarscode.edurank.repository.StudentRepository;
import com.ilgarscode.edurank.service.AdminService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Creates the first admin account on startup when no admin exists yet and
 * ADMIN_FIN / ADMIN_EMAIL / ADMIN_PASSWORD are configured.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final StudentRepository studentRepository;
    private final AdminService adminService;

    private final String fin;
    private final String email;
    private final String password;
    private final String name;
    private final String surname;

    public AdminBootstrap(
            StudentRepository studentRepository,
            AdminService adminService,
            @Value("${app.bootstrap-admin.fin:}") String fin,
            @Value("${app.bootstrap-admin.email:}") String email,
            @Value("${app.bootstrap-admin.password:}") String password,
            @Value("${app.bootstrap-admin.name:Admin}") String name,
            @Value("${app.bootstrap-admin.surname:EduRank}") String surname
    ) {
        this.studentRepository = studentRepository;
        this.adminService = adminService;
        this.fin = fin;
        this.email = email;
        this.password = password;
        this.name = name;
        this.surname = surname;
    }

    @Override
    public void run(ApplicationArguments args) {

        if (fin.isBlank() || email.isBlank() || password.isBlank()) {
            return;
        }

        if (studentRepository.existsByRole(Role.ADMIN)) {
            log.info("Admin account already exists, bootstrap skipped");
            return;
        }

        if (password.length() < 8) {
            log.warn("ADMIN_PASSWORD must be at least 8 characters, bootstrap skipped");
            return;
        }

        try {
            adminService.createAdmin(
                    new AdminCreateDto(fin, name, surname, email, password));
            log.info("Initial admin account created ({})", email);
        } catch (ApiException e) {
            log.warn("Initial admin account was not created: {}", e.getMessage());
        }
    }
}
