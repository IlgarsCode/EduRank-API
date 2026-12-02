package com.ilgarscode.edurank.service;

import com.ilgarscode.edurank.dto.question.QuestionRequestDto;
import com.ilgarscode.edurank.entity.Question;
import com.ilgarscode.edurank.exception.ConflictException;
import com.ilgarscode.edurank.exception.NotFoundException;
import com.ilgarscode.edurank.repository.ExamSessionAnswerRepository;
import com.ilgarscode.edurank.repository.ExamSessionQuestionRepository;
import com.ilgarscode.edurank.repository.QuestionRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class QuestionService {

    private final QuestionRepository repo;
    private final ExamSessionQuestionRepository sessionQuestionRepository;
    private final ExamSessionAnswerRepository sessionAnswerRepository;

    public QuestionService(
            QuestionRepository repo,
            ExamSessionQuestionRepository sessionQuestionRepository,
            ExamSessionAnswerRepository sessionAnswerRepository
    ) {
        this.repo = repo;
        this.sessionQuestionRepository = sessionQuestionRepository;
        this.sessionAnswerRepository = sessionAnswerRepository;
    }

    @Transactional
    public Question addQuestion(QuestionRequestDto dto) {
        Question question = new Question();
        apply(question, dto);
        return repo.save(question);
    }

    @Transactional(readOnly = true)
    public List<Question> getAll() {
        return repo.findAll(Sort.by("id"));
    }

    @Transactional
    public Question updateQuestion(Long id, QuestionRequestDto dto) {
        Question question = getEntity(id);
        apply(question, dto);
        return repo.save(question);
    }

    @Transactional
    public void deleteQuestion(Long id) {

        Question question = getEntity(id);

        if (sessionQuestionRepository.existsByQuestion_Id(id)
                || sessionAnswerRepository.existsByQuestion_Id(id)) {
            throw new ConflictException(
                    "Bu sual imtahan sessiyalarında istifadə olunub, silmək olmaz");
        }

        repo.delete(question);
    }

    private Question getEntity(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new NotFoundException("Sual tapılmadı"));
    }

    private static void apply(Question question, QuestionRequestDto dto) {
        question.setSubject(dto.subject().trim());
        question.setText(dto.text().trim());
        question.setOptionA(dto.optionA());
        question.setOptionB(dto.optionB());
        question.setOptionC(dto.optionC());
        question.setOptionD(dto.optionD());
        question.setCorrectAnswer(dto.correctAnswer().toUpperCase(Locale.ROOT));
    }
}
