package com.ilgarscode.edurank.controller;

import com.ilgarscode.edurank.dto.student.StudentChoicesDto;
import com.ilgarscode.edurank.dto.student.StudentRankingDto;
import com.ilgarscode.edurank.dto.student.StudentRegisterDto;
import com.ilgarscode.edurank.dto.student.StudentResponseDto;
import com.ilgarscode.edurank.dto.student.StudentResultDto;
import com.ilgarscode.edurank.security.CurrentUser;
import com.ilgarscode.edurank.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService service;
    private final CurrentUser currentUser;

    public StudentController(
            StudentService service,
            CurrentUser currentUser
    ) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public StudentResponseDto register(
            @Valid @RequestBody StudentRegisterDto dto
    ) {
        return service.register(dto);
    }

    /** Admin only (see SecurityConfig). */
    @GetMapping
    public List<StudentResponseDto> getAll() {
        return service.getAll();
    }

    @PostMapping("/{studentId}/choices")
    public StudentResponseDto saveChoices(
            @PathVariable String studentId,
            @Valid @RequestBody StudentChoicesDto dto
    ) {
        currentUser.requireSelfOrAdmin(
                studentId,
                "Başqa tələbənin seçimlərini dəyişə bilməzsiniz"
        );

        return service.saveChoices(studentId, dto.choices());
    }

    @GetMapping("/{studentId}/result")
    public StudentResultDto getResult(
            @PathVariable String studentId
    ) {
        currentUser.requireSelfOrAdmin(
                studentId,
                "Başqa tələbənin nəticəsinə baxa bilməzsiniz"
        );

        return service.getResult(studentId);
    }

    @GetMapping("/ranking")
    public List<StudentRankingDto> getRanking() {
        return service.getRanking(currentUser.id(), currentUser.isAdmin());
    }

    @GetMapping("/my-result")
    public StudentResultDto myResult() {
        return service.getResult(currentUser.id());
    }
}
