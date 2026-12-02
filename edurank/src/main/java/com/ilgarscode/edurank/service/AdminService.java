package com.ilgarscode.edurank.service;

import com.ilgarscode.edurank.dto.admin.AdminCreateDto;
import com.ilgarscode.edurank.dto.student.StudentResponseDto;
import com.ilgarscode.edurank.entity.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

    private final StudentService studentService;

    public AdminService(StudentService studentService) {
        this.studentService = studentService;
    }

    @Transactional
    public StudentResponseDto createAdmin(AdminCreateDto dto) {

        return StudentResponseDto.from(
                studentService.createAccount(
                        dto.id(),
                        dto.name(),
                        dto.surname(),
                        dto.email(),
                        dto.password(),
                        Role.ADMIN
                )
        );
    }
}
