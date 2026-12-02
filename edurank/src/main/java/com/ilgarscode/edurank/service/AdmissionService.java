package com.ilgarscode.edurank.service;

import com.ilgarscode.edurank.dto.admission.AdmissionSummaryDto;
import com.ilgarscode.edurank.dto.student.StudentResponseDto;
import com.ilgarscode.edurank.entity.AdmissionStatus;
import com.ilgarscode.edurank.entity.Major;
import com.ilgarscode.edurank.entity.Role;
import com.ilgarscode.edurank.entity.Student;
import com.ilgarscode.edurank.exception.BadRequestException;
import com.ilgarscode.edurank.exception.NotFoundException;
import com.ilgarscode.edurank.repository.MajorRepository;
import com.ilgarscode.edurank.repository.StudentRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Placement of students into majors.
 *
 * <ol>
 *   <li>Only accounts with role STUDENT take part.</li>
 *   <li>A student is eligible with a score >= passing score and at least one choice.</li>
 *   <li>Eligible students are processed by score (highest first; equal scores by FIN).</li>
 *   <li>Each student gets the first preferred major that still has free places.</li>
 * </ol>
 *
 * {@link Major#getQuota()} is the capacity and is never modified, so the
 * calculation can be repeated. Every run starts from a clean state and
 * replaces earlier placements and approvals.
 */
@Service
public class AdmissionService {

    static final Comparator<Student> BY_SCORE_DESC_THEN_ID =
            Comparator.comparing(Student::getScore, Comparator.reverseOrder())
                    .thenComparing(Student::getId);

    private final StudentRepository studentRepository;
    private final MajorRepository majorRepository;
    private final ExamConfigService examConfigService;

    public AdmissionService(
            StudentRepository studentRepository,
            MajorRepository majorRepository,
            ExamConfigService examConfigService
    ) {
        this.studentRepository = studentRepository;
        this.majorRepository = majorRepository;
        this.examConfigService = examConfigService;
    }

    @Transactional
    public AdmissionSummaryDto calculateAdmissions() {

        int passingScore = examConfigService.getPassingScore();

        List<Student> students = studentRepository.findByRole(Role.STUDENT);

        Map<String, Major> majorsByName = majorRepository.findAll()
                .stream()
                .collect(Collectors.toMap(
                        m -> m.getName().toLowerCase(Locale.ROOT),
                        Function.identity(),
                        (first, second) -> first
                ));

        Map<Long, Integer> freePlaces = new HashMap<>();
        majorsByName.values().forEach(m ->
                freePlaces.put(m.getId(), m.getQuota() == null ? 0 : m.getQuota()));

        for (Student student : students) {
            student.setAdmittedMajor(null);
            student.setApproved(false);
            student.setStatus(AdmissionStatus.REJECTED);
        }

        List<Student> eligible = students.stream()
                .filter(s -> s.getScore() != null)
                .filter(s -> s.getScore() >= passingScore)
                .filter(s -> s.getChoices() != null && !s.getChoices().isEmpty())
                .sorted(BY_SCORE_DESC_THEN_ID)
                .toList();

        int placed = 0;

        for (Student student : eligible) {
            for (String choice : student.getChoices()) {

                Major major = majorsByName.get(choice.toLowerCase(Locale.ROOT));

                if (major == null) {
                    continue;
                }

                int free = freePlaces.get(major.getId());

                if (free > 0) {
                    freePlaces.put(major.getId(), free - 1);
                    student.setAdmittedMajor(major.getName());
                    student.setStatus(AdmissionStatus.AWAITING_APPROVAL);
                    placed++;
                    break;
                }
            }
        }

        studentRepository.saveAll(students);

        return new AdmissionSummaryDto(
                "Qəbul nəticələri hesablandı",
                students.size(),
                placed,
                students.size() - placed
        );
    }

    @Transactional(readOnly = true)
    public List<StudentResponseDto> getResults() {

        Sort sort = Sort.by(
                Sort.Order.desc("score").nullsLast(),
                Sort.Order.asc("id")
        );

        return studentRepository.findByRole(Role.STUDENT, sort)
                .stream()
                .map(StudentResponseDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StudentResponseDto> getPendingResults() {

        return studentRepository
                .findByRoleAndStatus(Role.STUDENT, AdmissionStatus.AWAITING_APPROVAL)
                .stream()
                .map(StudentResponseDto::from)
                .toList();
    }

    @Transactional
    public StudentResponseDto approveStudent(String studentId) {

        Student student = getStudent(studentId);

        if (student.getStatus() != AdmissionStatus.AWAITING_APPROVAL) {
            throw new BadRequestException(
                    "Yalnız təsdiq gözləyən tələbə təsdiqlənə bilər");
        }

        student.setApproved(true);
        student.setStatus(AdmissionStatus.ADMITTED);

        return StudentResponseDto.from(student);
    }

    @Transactional
    public StudentResponseDto rejectStudent(String studentId) {

        Student student = getStudent(studentId);

        if (student.getStatus() != AdmissionStatus.AWAITING_APPROVAL
                && student.getStatus() != AdmissionStatus.ADMITTED) {
            throw new BadRequestException(
                    "Yalnız yerləşdirilmiş tələbə rədd edilə bilər");
        }

        student.setApproved(false);
        student.setStatus(AdmissionStatus.REJECTED);
        student.setAdmittedMajor(null);

        return StudentResponseDto.from(student);
    }

    private Student getStudent(String studentId) {
        return studentRepository.findById(studentId)
                .filter(s -> s.getRole() == Role.STUDENT)
                .orElseThrow(() -> new NotFoundException("Tələbə tapılmadı"));
    }
}
