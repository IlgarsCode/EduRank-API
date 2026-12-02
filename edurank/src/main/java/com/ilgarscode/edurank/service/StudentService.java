package com.ilgarscode.edurank.service;

import com.ilgarscode.edurank.dto.student.StudentRankingDto;
import com.ilgarscode.edurank.dto.student.StudentRegisterDto;
import com.ilgarscode.edurank.dto.student.StudentResponseDto;
import com.ilgarscode.edurank.dto.student.StudentResultDto;
import com.ilgarscode.edurank.entity.AdmissionStatus;
import com.ilgarscode.edurank.entity.Major;
import com.ilgarscode.edurank.entity.Role;
import com.ilgarscode.edurank.entity.Student;
import com.ilgarscode.edurank.exception.BadRequestException;
import com.ilgarscode.edurank.exception.ConflictException;
import com.ilgarscode.edurank.exception.NotFoundException;
import com.ilgarscode.edurank.repository.MajorRepository;
import com.ilgarscode.edurank.repository.StudentRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Service
public class StudentService {

    private final StudentRepository repo;
    private final MajorRepository majorRepository;
    private final PasswordEncoder passwordEncoder;

    public StudentService(
            StudentRepository repo,
            MajorRepository majorRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.repo = repo;
        this.majorRepository = majorRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public StudentResponseDto register(StudentRegisterDto dto) {

        Student student = createAccount(
                dto.id(),
                dto.name(),
                dto.surname(),
                dto.email(),
                dto.password(),
                Role.STUDENT
        );

        return StudentResponseDto.from(student);
    }

    /** Creates a student or admin account with normalised FIN and email. */
    @Transactional
    public Student createAccount(
            String fin,
            String name,
            String surname,
            String email,
            String rawPassword,
            Role role
    ) {

        String normalizedFin = fin.trim().toUpperCase(Locale.ROOT);
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        if (repo.existsById(normalizedFin)) {
            throw new ConflictException("Bu FIN artıq qeydiyyatdan keçib");
        }

        if (repo.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("Bu email artıq istifadə olunur");
        }

        Student student = new Student();
        student.setId(normalizedFin);
        student.setName(name.trim());
        student.setSurname(surname.trim());
        student.setEmail(normalizedEmail);
        student.setPassword(passwordEncoder.encode(rawPassword));
        student.setRole(role);

        if (role == Role.STUDENT) {
            student.setStatus(AdmissionStatus.PENDING);
            student.setApproved(false);
        } else {
            student.setApproved(true);
        }

        return repo.save(student);
    }

    @Transactional(readOnly = true)
    public List<StudentResponseDto> getAll() {
        return repo.findAll(Sort.by("id"))
                .stream()
                .map(StudentResponseDto::from)
                .toList();
    }

    @Transactional
    public StudentResponseDto saveChoices(
            String studentId,
            List<String> choices
    ) {

        Student student = getEntity(studentId);

        if (student.getRole() != Role.STUDENT) {
            throw new BadRequestException(
                    "İxtisas seçimi yalnız tələbələr üçündür"
            );
        }

        List<String> resolved = new ArrayList<>();
        Set<Long> seen = new HashSet<>();

        for (String choice : choices) {

            Major major = majorRepository
                    .findByNameIgnoreCase(choice.trim())
                    .orElseThrow(() -> new BadRequestException(
                            "İxtisas tapılmadı: " + choice));

            if (!seen.add(major.getId())) {
                throw new BadRequestException(
                        "İxtisas təkrar seçilib: " + major.getName());
            }

            // Store the canonical name, in the order given by the student.
            resolved.add(major.getName());
        }

        student.getChoices().clear();
        student.getChoices().addAll(resolved);

        return StudentResponseDto.from(student);
    }

    @Transactional(readOnly = true)
    public StudentResultDto getResult(String studentId) {

        Student student = getEntity(studentId);

        return new StudentResultDto(
                student.getId(),
                student.getFullName(),
                student.getScore(),
                student.getAdmittedMajor(),
                student.getStatus() == null ? null : student.getStatus().getLabel()
        );
    }

    /**
     * Ranking of students who took the exam. Equal scores share a rank
     * (1, 1, 3). Other students' FIN codes are masked unless the viewer
     * is an admin.
     */
    @Transactional(readOnly = true)
    public List<StudentRankingDto> getRanking(
            String viewerId,
            boolean viewerIsAdmin
    ) {

        List<Student> students =
                repo.findByRoleAndScoreIsNotNullOrderByScoreDescIdAsc(Role.STUDENT);

        List<StudentRankingDto> ranking = new ArrayList<>();

        Integer previousScore = null;
        int rank = 0;

        for (int i = 0; i < students.size(); i++) {

            Student student = students.get(i);

            if (!Objects.equals(student.getScore(), previousScore)) {
                rank = i + 1;
                previousScore = student.getScore();
            }

            boolean showFin = viewerIsAdmin || student.getId().equals(viewerId);

            ranking.add(new StudentRankingDto(
                    rank,
                    showFin ? student.getId() : maskFin(student.getId()),
                    student.getFullName(),
                    student.getScore()
            ));
        }

        return ranking;
    }

    public Student getEntity(String studentId) {
        return repo.findById(studentId)
                .orElseThrow(() -> new NotFoundException("Tələbə tapılmadı"));
    }

    static String maskFin(String fin) {
        if (fin == null || fin.length() <= 3) {
            return "***";
        }

        return fin.substring(0, 2)
                + "*".repeat(fin.length() - 3)
                + fin.substring(fin.length() - 1);
    }
}
