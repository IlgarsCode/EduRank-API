package com.ilgarscode.edurank.service;

import com.ilgarscode.edurank.dto.major.MajorRequestDto;
import com.ilgarscode.edurank.entity.Major;
import com.ilgarscode.edurank.exception.ConflictException;
import com.ilgarscode.edurank.exception.NotFoundException;
import com.ilgarscode.edurank.repository.MajorRepository;
import com.ilgarscode.edurank.repository.StudentRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MajorService {

    private final MajorRepository repository;
    private final StudentRepository studentRepository;

    public MajorService(
            MajorRepository repository,
            StudentRepository studentRepository
    ) {
        this.repository = repository;
        this.studentRepository = studentRepository;
    }

    @Transactional
    public Major create(MajorRequestDto dto) {

        String name = dto.name().trim();

        if (repository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Bu adda ixtisas artıq mövcuddur");
        }

        Major major = new Major();
        major.setName(name);
        major.setQuota(dto.quota());

        return repository.save(major);
    }

    @Transactional(readOnly = true)
    public List<Major> getAll() {
        return repository.findAll(Sort.by("name"));
    }

    /**
     * Updates a major. Students' choices and placements refer to majors by
     * name, so a rename is applied to them as well.
     */
    @Transactional
    public Major update(Long id, MajorRequestDto dto) {

        Major major = getEntity(id);

        String oldName = major.getName();
        String newName = dto.name().trim();

        if (!newName.equalsIgnoreCase(oldName)
                && repository.existsByNameIgnoreCase(newName)) {
            throw new ConflictException("Bu adda ixtisas artıq mövcuddur");
        }

        major.setName(newName);
        major.setQuota(dto.quota());
        repository.save(major);

        if (!newName.equals(oldName)) {
            studentRepository.renameChosenMajor(oldName, newName);
            studentRepository.renameAdmittedMajor(oldName, newName);
        }

        return major;
    }

    @Transactional
    public void delete(Long id) {

        Major major = getEntity(id);

        if (studentRepository.isMajorChosen(major.getName())
                || studentRepository.existsByAdmittedMajorIgnoreCase(major.getName())) {
            throw new ConflictException(
                    "Bu ixtisas tələbələr tərəfindən seçilib, silmək olmaz");
        }

        repository.delete(major);
    }

    private Major getEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("İxtisas tapılmadı"));
    }
}
