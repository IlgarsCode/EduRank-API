package com.ilgarscode.edurank.controller;

import com.ilgarscode.edurank.dto.exam.ExamAnswerDto;
import com.ilgarscode.edurank.dto.exam.ExamSessionDto;
import com.ilgarscode.edurank.dto.exam.ExamStartResponseDto;
import com.ilgarscode.edurank.dto.exam.ExamSubmitDto;
import com.ilgarscode.edurank.dto.exam.ExamSubmitResponseDto;
import com.ilgarscode.edurank.dto.exam.ExamWindowDto;
import com.ilgarscode.edurank.dto.student.StudentAnswerHistoryDto;
import com.ilgarscode.edurank.security.CurrentUser;
import com.ilgarscode.edurank.service.ExamService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/exam")
public class ExamController {

    private final ExamService examService;
    private final CurrentUser currentUser;

    public ExamController(
            ExamService examService,
            CurrentUser currentUser
    ) {
        this.examService = examService;
        this.currentUser = currentUser;
    }

    @PostMapping("/start")
    @PreAuthorize("hasRole('STUDENT')")
    public ExamStartResponseDto startExam() {
        return examService.startExam(currentUser.id());
    }

    @PostMapping("/submit/{sessionId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ExamSubmitResponseDto submitExam(
            @PathVariable Long sessionId,
            @Valid @RequestBody ExamSubmitDto dto
    ) {
        return examService.submitExam(
                sessionId,
                currentUser.id(),
                dto.answers()
        );
    }

    @GetMapping("/status/{sessionId}")
    public ExamSessionDto status(@PathVariable Long sessionId) {
        return examService.getSession(sessionId);
    }

    @GetMapping("/my-last-session")
    public ExamSessionDto myLastSession() {
        return examService.getLastSession(currentUser.id());
    }

    @GetMapping("/history")
    public List<ExamSessionDto> myHistory() {
        return examService.getHistory(currentUser.id());
    }

    @GetMapping("/history/{studentId}")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ExamSessionDto> studentHistory(
            @PathVariable String studentId
    ) {
        return examService.getHistory(studentId);
    }

    @GetMapping("/answers/{sessionId}")
    public List<ExamAnswerDto> getAnswers(@PathVariable Long sessionId) {
        return examService.getAnswers(sessionId);
    }

    @GetMapping("/window/{sessionId}")
    public ExamWindowDto getExamWindow(@PathVariable Long sessionId) {
        return examService.getWindow(sessionId);
    }

    @GetMapping("/review/{sessionId}")
    public List<StudentAnswerHistoryDto> reviewExam(
            @PathVariable Long sessionId
    ) {
        return examService.getReview(sessionId);
    }
}
