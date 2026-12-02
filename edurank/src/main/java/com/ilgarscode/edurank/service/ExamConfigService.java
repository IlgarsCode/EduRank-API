package com.ilgarscode.edurank.service;

import com.ilgarscode.edurank.dto.config.ExamConfigRequestDto;
import com.ilgarscode.edurank.entity.ExamConfig;
import com.ilgarscode.edurank.repository.ExamConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExamConfigService {

    static final int DEFAULT_QUESTION_COUNT = 5;
    static final int DEFAULT_DURATION_MINUTES = 30;
    static final int DEFAULT_PASSING_SCORE = 50;

    private final ExamConfigRepository repository;

    public ExamConfigService(
            ExamConfigRepository repository
    ) {
        this.repository = repository;
    }

    /** Returns the single configuration row, creating the defaults if needed. */
    @Transactional
    public ExamConfig getConfig() {

        return repository.findAll()
                .stream()
                .findFirst()
                .orElseGet(() -> {

                    ExamConfig config = new ExamConfig();

                    config.setQuestionCount(DEFAULT_QUESTION_COUNT);
                    config.setDurationMinutes(DEFAULT_DURATION_MINUTES);
                    config.setPassingScore(DEFAULT_PASSING_SCORE);

                    return repository.save(config);
                });
    }

    public int getPassingScore() {
        Integer passingScore = getConfig().getPassingScore();
        return passingScore == null ? 0 : passingScore;
    }

    @Transactional
    public ExamConfig update(ExamConfigRequestDto dto) {

        ExamConfig current = getConfig();

        current.setQuestionCount(dto.questionCount());
        current.setDurationMinutes(dto.durationMinutes());
        current.setPassingScore(dto.passingScore());

        return repository.save(current);
    }
}
