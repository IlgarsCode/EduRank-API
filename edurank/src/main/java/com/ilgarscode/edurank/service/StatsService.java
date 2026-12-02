package com.ilgarscode.edurank.service;

import com.ilgarscode.edurank.dto.stats.StatsDto;
import com.ilgarscode.edurank.entity.AdmissionStatus;
import com.ilgarscode.edurank.entity.Role;
import com.ilgarscode.edurank.repository.StudentRepository;
import com.ilgarscode.edurank.repository.StudentRepository.ScoreStatistics;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StatsService {

    private final StudentRepository repository;

    public StatsService(StudentRepository repository) {
        this.repository = repository;
    }

    /** Aggregates are computed in the database; admins are not counted. */
    @Transactional(readOnly = true)
    public StatsDto getStats() {

        ScoreStatistics scores = repository.scoreStatistics(Role.STUDENT);

        double average = scores.getAverage() == null
                ? 0
                : Math.round(scores.getAverage() * 100.0) / 100.0;

        return new StatsDto(
                repository.countByRole(Role.STUDENT),
                scores.getParticipants() == null ? 0 : scores.getParticipants(),
                repository.countByRoleAndStatus(Role.STUDENT, AdmissionStatus.ADMITTED),
                average,
                scores.getHighest() == null ? 0 : scores.getHighest(),
                scores.getLowest() == null ? 0 : scores.getLowest()
        );
    }
}
