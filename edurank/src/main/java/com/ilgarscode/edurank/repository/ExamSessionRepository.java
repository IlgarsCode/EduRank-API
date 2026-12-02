package com.ilgarscode.edurank.repository;

import com.ilgarscode.edurank.entity.ExamSession;
import com.ilgarscode.edurank.entity.ExamStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ExamSessionRepository
        extends JpaRepository<ExamSession, Long> {

    /** Locks the session row so it cannot be finished twice concurrently. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ExamSession s where s.id = :id")
    Optional<ExamSession> findByIdForUpdate(@Param("id") Long id);

    List<ExamSession> findByStudent_IdOrderByIdDesc(String studentId);

    Optional<ExamSession> findTopByStudent_IdOrderByIdDesc(String studentId);

    Optional<ExamSession> findFirstByStudent_IdAndStatusOrderByIdDesc(
            String studentId,
            ExamStatus status
    );

    boolean existsByStudent_IdAndStatus(String studentId, ExamStatus status);

    List<ExamSession> findAllByOrderByIdDesc();

    @Query("""
            select s.id from ExamSession s
            where s.status = :status and s.endsAt < :before
            """)
    List<Long> findIdsByStatusAndEndsAtBefore(
            @Param("status") ExamStatus status,
            @Param("before") LocalDateTime before
    );
}
