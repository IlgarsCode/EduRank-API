package com.ilgarscode.edurank.repository;

import com.ilgarscode.edurank.entity.AdmissionStatus;
import com.ilgarscode.edurank.entity.Role;
import com.ilgarscode.edurank.entity.Student;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, String> {

    Optional<Student> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByRole(Role role);

    long countByRole(Role role);

    long countByRoleAndStatus(Role role, AdmissionStatus status);

    List<Student> findByRole(Role role);

    List<Student> findByRole(Role role, Sort sort);

    List<Student> findByRoleAndStatus(Role role, AdmissionStatus status);

    List<Student> findByRoleAndScoreIsNotNullOrderByScoreDescIdAsc(Role role);

    /** Locks the row so that two parallel exam starts cannot both succeed. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Student s where s.id = :id")
    Optional<Student> findByIdForUpdate(@Param("id") String id);

    @Query("""
            select count(s) as participants,
                   avg(s.score) as average,
                   max(s.score) as highest,
                   min(s.score) as lowest
            from Student s
            where s.role = :role and s.score is not null
            """)
    ScoreStatistics scoreStatistics(@Param("role") Role role);

    @Query(value = """
            select count(*) > 0 from student_choices
            where lower(choices) = lower(:majorName)
            """, nativeQuery = true)
    boolean isMajorChosen(@Param("majorName") String majorName);

    boolean existsByAdmittedMajorIgnoreCase(String majorName);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            update student_choices set choices = :newName
            where lower(choices) = lower(:oldName)
            """, nativeQuery = true)
    int renameChosenMajor(
            @Param("oldName") String oldName,
            @Param("newName") String newName
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Student s set s.admittedMajor = :newName
            where lower(s.admittedMajor) = lower(:oldName)
            """)
    int renameAdmittedMajor(
            @Param("oldName") String oldName,
            @Param("newName") String newName
    );

    interface ScoreStatistics {
        Long getParticipants();
        Double getAverage();
        Integer getHighest();
        Integer getLowest();
    }
}
