package com.ilgarscode.edurank.service;

import com.ilgarscode.edurank.dto.admission.AdmissionSummaryDto;
import com.ilgarscode.edurank.entity.AdmissionStatus;
import com.ilgarscode.edurank.entity.Major;
import com.ilgarscode.edurank.entity.Role;
import com.ilgarscode.edurank.entity.Student;
import com.ilgarscode.edurank.repository.MajorRepository;
import com.ilgarscode.edurank.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdmissionServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private MajorRepository majorRepository;

    @Mock
    private ExamConfigService examConfigService;

    @InjectMocks
    private AdmissionService admissionService;

    private final List<Major> majors = new ArrayList<>();
    private final List<Student> students = new ArrayList<>();

    @BeforeEach
    void setUp() {
        when(examConfigService.getPassingScore()).thenReturn(50);
        when(studentRepository.findByRole(Role.STUDENT)).thenReturn(students);
        when(majorRepository.findAll()).thenReturn(majors);
    }

    @Test
    void studentWithoutScoreIsNotPlacedAheadOfHigherScore() {
        major(1L, "CS", 1);
        Student noExam = student("AAA0001", null, "CS");
        Student best = student("BBB0002", 100, "CS");

        admissionService.calculateAdmissions();

        assertThat(best.getAdmittedMajor()).isEqualTo("CS");
        assertThat(best.getStatus()).isEqualTo(AdmissionStatus.AWAITING_APPROVAL);
        assertThat(noExam.getAdmittedMajor()).isNull();
        assertThat(noExam.getStatus()).isEqualTo(AdmissionStatus.REJECTED);
    }

    @Test
    void studentBelowPassingScoreIsRejected() {
        major(1L, "CS", 5);
        Student weak = student("AAA0001", 49, "CS");
        Student enough = student("BBB0002", 50, "CS");

        admissionService.calculateAdmissions();

        assertThat(weak.getStatus()).isEqualTo(AdmissionStatus.REJECTED);
        assertThat(enough.getAdmittedMajor()).isEqualTo("CS");
    }

    @Test
    void fullMajorFallsBackToNextChoice() {
        major(1L, "CS", 1);
        major(2L, "Math", 1);
        Student first = student("AAA0001", 90, "CS", "Math");
        Student second = student("BBB0002", 80, "CS", "Math");

        admissionService.calculateAdmissions();

        assertThat(first.getAdmittedMajor()).isEqualTo("CS");
        assertThat(second.getAdmittedMajor()).isEqualTo("Math");
    }

    @Test
    void equalScoresAreOrderedByFin() {
        major(1L, "CS", 1);
        Student later = student("ZZZ0009", 70, "CS");
        Student earlier = student("AAA0001", 70, "CS");

        admissionService.calculateAdmissions();

        assertThat(earlier.getAdmittedMajor()).isEqualTo("CS");
        assertThat(later.getAdmittedMajor()).isNull();
    }

    @Test
    void choicesMatchMajorNamesIgnoringCase() {
        major(1L, "Computer Science", 1);
        Student student = student("AAA0001", 80, "computer science");

        admissionService.calculateAdmissions();

        assertThat(student.getAdmittedMajor()).isEqualTo("Computer Science");
    }

    @Test
    void quotaIsNotModifiedAndRerunGivesSameResult() {
        Major cs = major(1L, "CS", 1);
        Student a = student("AAA0001", 90, "CS");
        Student b = student("BBB0002", 80, "CS");

        AdmissionSummaryDto first = admissionService.calculateAdmissions();
        AdmissionSummaryDto second = admissionService.calculateAdmissions();

        assertThat(cs.getQuota()).isEqualTo(1);
        verify(majorRepository, never()).save(any());
        assertThat(second).isEqualTo(first);
        assertThat(first.placedStudents()).isEqualTo(1);
        assertThat(a.getAdmittedMajor()).isEqualTo("CS");
        assertThat(b.getAdmittedMajor()).isNull();
    }

    @Test
    void rerunResetsPreviousApproval() {
        major(1L, "CS", 1);
        Student student = student("AAA0001", 90, "CS");
        student.setApproved(true);
        student.setStatus(AdmissionStatus.ADMITTED);

        admissionService.calculateAdmissions();

        assertThat(student.getApproved()).isFalse();
        assertThat(student.getStatus()).isEqualTo(AdmissionStatus.AWAITING_APPROVAL);
    }

    @Test
    void onlyStudentAccountsAreLoaded() {
        admissionService.calculateAdmissions();

        verify(studentRepository).findByRole(Role.STUDENT);
        verify(studentRepository, never()).findAll();
    }

    private Major major(Long id, String name, int quota) {
        Major major = new Major();
        ReflectionTestUtils.setField(major, "id", id);
        major.setName(name);
        major.setQuota(quota);
        majors.add(major);
        return major;
    }

    private Student student(String fin, Integer score, String... choices) {
        Student student = new Student();
        student.setId(fin);
        student.setRole(Role.STUDENT);
        student.setScore(score);
        student.setChoices(new ArrayList<>(List.of(choices)));
        students.add(student);
        return student;
    }
}
