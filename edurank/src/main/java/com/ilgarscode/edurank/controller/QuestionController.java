package com.ilgarscode.edurank.controller;

import com.ilgarscode.edurank.dto.question.QuestionRequestDto;
import com.ilgarscode.edurank.entity.Question;
import com.ilgarscode.edurank.service.QuestionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Admin only: these responses include the correct answer. */
@RestController
@RequestMapping("/api/questions")
public class QuestionController {

    private final QuestionService service;

    public QuestionController(
            QuestionService service
    ) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Question add(
            @Valid @RequestBody QuestionRequestDto dto
    ) {
        return service.addQuestion(dto);
    }

    @GetMapping
    public List<Question> getAll() {
        return service.getAll();
    }

    @PutMapping("/{id}")
    public Question update(
            @PathVariable Long id,
            @Valid @RequestBody QuestionRequestDto dto
    ) {
        return service.updateQuestion(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long id
    ) {
        service.deleteQuestion(id);
    }
}
