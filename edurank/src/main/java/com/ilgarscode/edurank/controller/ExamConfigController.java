package com.ilgarscode.edurank.controller;

import com.ilgarscode.edurank.dto.config.ExamConfigRequestDto;
import com.ilgarscode.edurank.entity.ExamConfig;
import com.ilgarscode.edurank.service.ExamConfigService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/exam-config")
public class ExamConfigController {

    private final ExamConfigService service;

    public ExamConfigController(
            ExamConfigService service
    ) {
        this.service = service;
    }

    @GetMapping
    public ExamConfig getConfig() {
        return service.getConfig();
    }

    @PutMapping
    public ExamConfig update(
            @Valid @RequestBody ExamConfigRequestDto dto
    ) {
        return service.update(dto);
    }
}
