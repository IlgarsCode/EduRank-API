package com.ilgarscode.edurank.controller;

import com.ilgarscode.edurank.dto.admin.AdminCreateDto;
import com.ilgarscode.edurank.dto.exam.ExamSessionDto;
import com.ilgarscode.edurank.dto.student.StudentResponseDto;
import com.ilgarscode.edurank.service.AdminService;
import com.ilgarscode.edurank.service.ExamService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final ExamService examService;

    public AdminController(
            AdminService adminService,
            ExamService examService
    ) {
        this.adminService = adminService;
        this.examService = examService;
    }

    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public StudentResponseDto createAdmin(
            @Valid @RequestBody AdminCreateDto dto
    ) {
        return adminService.createAdmin(dto);
    }

    @GetMapping("/exam-results")
    public List<ExamSessionDto> getAllExamResults() {
        return examService.getAllSessions();
    }

    @GetMapping("/exam-results/{studentId}")
    public List<ExamSessionDto> getStudentResults(
            @PathVariable String studentId
    ) {
        return examService.getHistory(studentId);
    }
}
