package com.ilgarscode.edurank.controller;

import com.ilgarscode.edurank.dto.admission.AdmissionSummaryDto;
import com.ilgarscode.edurank.dto.student.StudentResponseDto;
import com.ilgarscode.edurank.service.AdmissionService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admission")
public class AdmissionController {

    private final AdmissionService service;

    public AdmissionController(
            AdmissionService service
    ) {
        this.service = service;
    }

    @GetMapping("/pending")
    public List<StudentResponseDto> pending() {
        return service.getPendingResults();
    }

    @PostMapping("/approve/{studentId}")
    public StudentResponseDto approve(
            @PathVariable String studentId
    ) {
        return service.approveStudent(studentId);
    }

    @PostMapping("/reject/{studentId}")
    public StudentResponseDto reject(
            @PathVariable String studentId
    ) {
        return service.rejectStudent(studentId);
    }

    @PostMapping("/calculate")
    public AdmissionSummaryDto calculate() {
        return service.calculateAdmissions();
    }

    @GetMapping("/results")
    public List<StudentResponseDto> results() {
        return service.getResults();
    }
}
