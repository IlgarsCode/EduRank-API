package com.ilgarscode.edurank.controller;

import com.ilgarscode.edurank.dto.major.MajorRequestDto;
import com.ilgarscode.edurank.entity.Major;
import com.ilgarscode.edurank.service.MajorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/majors")
public class MajorController {

    private final MajorService service;

    public MajorController(
            MajorService service
    ) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Major addMajor(
            @Valid @RequestBody MajorRequestDto dto
    ) {
        return service.create(dto);
    }

    /** Readable by students too, so they can choose majors. */
    @GetMapping
    public List<Major> getAll() {
        return service.getAll();
    }

    @PutMapping("/{id}")
    public Major update(
            @PathVariable Long id,
            @Valid @RequestBody MajorRequestDto dto
    ) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long id
    ) {
        service.delete(id);
    }
}
