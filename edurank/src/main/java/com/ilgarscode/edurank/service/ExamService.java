package com.ilgarscode.edurank.service;

import com.ilgarscode.edurank.dto.exam.ExamAnswerDto;
import com.ilgarscode.edurank.dto.exam.ExamSessionDto;
import com.ilgarscode.edurank.dto.exam.ExamStartResponseDto;
import com.ilgarscode.edurank.dto.exam.ExamSubmitResponseDto;
import com.ilgarscode.edurank.dto.exam.ExamWindowDto;
import com.ilgarscode.edurank.dto.exam.QuestionResponseDto;
import com.ilgarscode.edurank.dto.student.StudentAnswerHistoryDto;
import com.ilgarscode.edurank.entity.AuditAction;
import com.ilgarscode.edurank.entity.ExamConfig;
import com.ilgarscode.edurank.entity.ExamSession;
import com.ilgarscode.edurank.entity.ExamSessionAnswer;
import com.ilgarscode.edurank.entity.ExamSessionQuestion;
import com.ilgarscode.edurank.entity.ExamStatus;
import com.ilgarscode.edurank.entity.Question;
import com.ilgarscode.edurank.entity.Role;
import com.ilgarscode.edurank.entity.Student;
import com.ilgarscode.edurank.exception.BadRequestException;
import com.ilgarscode.edurank.exception.ConflictException;
import com.ilgarscode.edurank.exception.ExamTimeExpiredException;
import com.ilgarscode.edurank.exception.ForbiddenException;
import com.ilgarscode.edurank.exception.NotFoundException;
import com.ilgarscode.edurank.repository.ExamSessionAnswerRepository;
import com.ilgarscode.edurank.repository.ExamSessionQuestionRepository;
import com.ilgarscode.edurank.repository.ExamSessionRepository;
import com.ilgarscode.edurank.repository.QuestionRepository;
import com.ilgarscode.edurank.repository.StudentRepository;
import com.ilgarscode.edurank.security.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Exam lifecycle: start, submit, automatic finish and the read-only views.
 * The score is a percentage: round(correct * 100 / number of questions).
 */
@Service
public class ExamService {

    private final ExamSessionRepository sessionRepository;
    private final ExamSessionQuestionRepository sessionQuestionRepository;
    private final ExamSessionAnswerRepository sessionAnswerRepository;
    private final QuestionRepository questionRepository;
    private final StudentRepository studentRepository;
    private final ExamConfigService examConfigService;
    private final AuditLogService auditLogService;
    private final CurrentUser currentUser;

    /** Extra seconds accepted after endsAt, to absorb network latency. */
    private final long submitGraceSeconds;

    public ExamService(
            ExamSessionRepository sessionRepository,
            ExamSessionQuestionRepository sessionQuestionRepository,
            ExamSessionAnswerRepository sessionAnswerRepository,
            QuestionRepository questionRepository,
            StudentRepository studentRepository,
            ExamConfigService examConfigService,
            AuditLogService auditLogService,
            CurrentUser currentUser,
            @Value("${app.exam.submit-grace-seconds:15}") long submitGraceSeconds
    ) {
        this.sessionRepository = sessionRepository;
        this.sessionQuestionRepository = sessionQuestionRepository;
        this.sessionAnswerRepository = sessionAnswerRepository;
        this.questionRepository = questionRepository;
        this.studentRepository = studentRepository;
        this.examConfigService = examConfigService;
        this.auditLogService = auditLogService;
        this.currentUser = currentUser;
        this.submitGraceSeconds = submitGraceSeconds;
    }

    // ------------------------------------------------------------------
    // Start / submit
    // ------------------------------------------------------------------

    /**
     * Starts the exam for a student, or resumes the active session if the
     * student already started one. Each student can finish the exam once.
     */
    @Transactional
    public ExamStartResponseDto startExam(String studentId) {

        // Row lock: two parallel requests cannot create two sessions.
        Student student = studentRepository.findByIdForUpdate(studentId)
                .orElseThrow(() -> new NotFoundException("Tələbə tapılmadı"));

        if (student.getRole() != Role.STUDENT) {
            throw new ForbiddenException("İmtahanı yalnız tələbələr verə bilər");
        }

        if (sessionRepository.existsByStudent_IdAndStatus(
                studentId, ExamStatus.FINISHED)) {
            throw new ConflictException("Bu tələbə artıq imtahan verib");
        }

        LocalDateTime now = LocalDateTime.now();

        Optional<ExamSession> active =
                sessionRepository.findFirstByStudent_IdAndStatusOrderByIdDesc(
                        studentId, ExamStatus.ACTIVE);

        if (active.isPresent()) {
            ExamSession session = active.get();

            if (isPastDeadline(session, now)) {
                // The scheduler will close it within seconds.
                throw new ConflictException("Bu tələbə artıq imtahan verib");
            }

            return toStartResponse(session, loadQuestions(session), now);
        }

        ExamConfig config = examConfigService.getConfig();

        List<Question> questions =
                questionRepository.findRandom(config.getQuestionCount());

        if (questions.isEmpty()) {
            throw new BadRequestException("İmtahan üçün sual əlavə edilməyib");
        }

        ExamSession session = new ExamSession();
        session.setStudent(student);
        session.setStatus(ExamStatus.ACTIVE);
        session.setStartedAt(now);
        session.setEndsAt(now.plusMinutes(config.getDurationMinutes()));

        session = sessionRepository.save(session);

        List<ExamSessionQuestion> sessionQuestions = new ArrayList<>();

        for (Question question : questions) {
            ExamSessionQuestion sq = new ExamSessionQuestion();
            sq.setSession(session);
            sq.setQuestion(question);
            sessionQuestions.add(sq);
        }

        sessionQuestionRepository.saveAll(sessionQuestions);

        auditLogService.log(studentId, AuditAction.EXAM_STARTED);

        return toStartResponse(session, questions, now);
    }

    /**
     * Submits the answer sheet of the caller's own active session.
     * A late submission closes the session without counting the answers.
     */
    @Transactional(noRollbackFor = ExamTimeExpiredException.class)
    public ExamSubmitResponseDto submitExam(
            Long sessionId,
            String studentId,
            Map<Long, String> answers
    ) {

        ExamSession session = sessionRepository.findByIdForUpdate(sessionId)
                .orElseThrow(() -> new NotFoundException("Sessiya tapılmadı"));

        if (!session.getStudent().getId().equals(studentId)) {
            throw new ForbiddenException("Bu sessiya sizə aid deyil");
        }

        if (session.getStatus() == ExamStatus.FINISHED) {
            throw new ConflictException("İmtahan artıq bitib");
        }

        if (isPastDeadline(session, LocalDateTime.now())) {
            finish(session, Map.of(), AuditAction.TIME_EXPIRED);
            throw new ExamTimeExpiredException();
        }

        return finish(session, answers, AuditAction.EXAM_SUBMITTED);
    }

    /** IDs of active sessions whose time (plus grace period) is over. */
    @Transactional(readOnly = true)
    public List<Long> findExpiredSessionIds() {
        return sessionRepository.findIdsByStatusAndEndsAtBefore(
                ExamStatus.ACTIVE,
                LocalDateTime.now().minusSeconds(submitGraceSeconds)
        );
    }

    /** Closes one expired session (called by the scheduler). */
    @Transactional
    public boolean finishIfExpired(Long sessionId) {

        ExamSession session =
                sessionRepository.findByIdForUpdate(sessionId).orElse(null);

        if (session == null
                || session.getStatus() != ExamStatus.ACTIVE
                || !isPastDeadline(session, LocalDateTime.now())) {
            return false;
        }

        finish(session, Map.of(), AuditAction.EXAM_AUTO_FINISHED);
        return true;
    }

    /** The only place where a session is scored and closed. */
    private ExamSubmitResponseDto finish(
            ExamSession session,
            Map<Long, String> answers,
            AuditAction action
    ) {

        List<ExamSessionQuestion> sessionQuestions =
                sessionQuestionRepository.findBySessionOrderByIdAsc(session);

        List<ExamSessionAnswer> toSave = new ArrayList<>();
        int correct = 0;

        for (ExamSessionQuestion sq : sessionQuestions) {

            Question question = sq.getQuestion();
            String answer = answers.get(question.getId());

            if (answer == null) {
                continue;
            }

            String selected = answer.trim().toUpperCase(Locale.ROOT);

            ExamSessionAnswer sessionAnswer = new ExamSessionAnswer();
            sessionAnswer.setSession(session);
            sessionAnswer.setQuestion(question);
            sessionAnswer.setSelectedAnswer(selected);
            toSave.add(sessionAnswer);

            if (isCorrect(question, selected)) {
                correct++;
            }
        }

        sessionAnswerRepository.saveAll(toSave);

        int total = sessionQuestions.size();
        int score = total == 0 ? 0 : (int) Math.round(correct * 100.0 / total);

        session.setScore(score);
        session.setStatus(ExamStatus.FINISHED);

        Student student = session.getStudent();
        student.setScore(score);

        auditLogService.log(student.getId(), action);

        return new ExamSubmitResponseDto(
                session.getId(),
                score,
                correct,
                total,
                score >= examConfigService.getPassingScore()
        );
    }

    // ------------------------------------------------------------------
    // Read-only views (owner or admin)
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public ExamWindowDto getWindow(Long sessionId) {

        ExamSession session = loadAccessibleSession(
                sessionId, "Bu sessiyaya giriş icazəniz yoxdur");

        List<QuestionResponseDto> questions = loadQuestions(session)
                .stream()
                .map(QuestionResponseDto::from)
                .toList();

        return new ExamWindowDto(
                session.getId(),
                session.getStatus(),
                session.getStartedAt(),
                session.getEndsAt(),
                remainingSeconds(session, LocalDateTime.now()),
                questions.size(),
                questions
        );
    }

    @Transactional(readOnly = true)
    public List<StudentAnswerHistoryDto> getReview(Long sessionId) {

        ExamSession session = loadAccessibleSession(
                sessionId, "Bu nəticəyə baxa bilməzsiniz");

        if (session.getStatus() != ExamStatus.FINISHED) {
            throw new BadRequestException(
                    "Nəticəyə imtahan bitdikdən sonra baxmaq olar");
        }

        Map<Long, String> selectedByQuestion = sessionAnswerRepository
                .findBySessionOrderByIdAsc(session)
                .stream()
                .collect(Collectors.toMap(
                        a -> a.getQuestion().getId(),
                        ExamSessionAnswer::getSelectedAnswer,
                        (first, second) -> first
                ));

        return loadQuestions(session)
                .stream()
                .map(question -> {
                    String selected = selectedByQuestion.get(question.getId());

                    return new StudentAnswerHistoryDto(
                            question.getId(),
                            question.getText(),
                            selected,
                            question.getCorrectAnswer(),
                            selected != null && isCorrect(question, selected)
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ExamAnswerDto> getAnswers(Long sessionId) {

        ExamSession session = loadAccessibleSession(
                sessionId, "Bu cavablara baxa bilməzsiniz");

        return sessionAnswerRepository.findBySessionOrderByIdAsc(session)
                .stream()
                .map(a -> new ExamAnswerDto(
                        a.getQuestion().getId(),
                        a.getSelectedAnswer()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ExamSessionDto getSession(Long sessionId) {
        return ExamSessionDto.from(loadAccessibleSession(
                sessionId, "Bu sessiyaya giriş icazəniz yoxdur"));
    }

    @Transactional(readOnly = true)
    public ExamSessionDto getLastSession(String studentId) {
        return sessionRepository.findTopByStudent_IdOrderByIdDesc(studentId)
                .map(ExamSessionDto::from)
                .orElseThrow(() -> new NotFoundException("Sessiya tapılmadı"));
    }

    @Transactional(readOnly = true)
    public List<ExamSessionDto> getHistory(String studentId) {
        return sessionRepository.findByStudent_IdOrderByIdDesc(studentId)
                .stream()
                .map(ExamSessionDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ExamSessionDto> getAllSessions() {
        return sessionRepository.findAllByOrderByIdDesc()
                .stream()
                .map(ExamSessionDto::from)
                .toList();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private ExamSession loadAccessibleSession(Long sessionId, String deniedMessage) {

        ExamSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new NotFoundException("Sessiya tapılmadı"));

        currentUser.requireSelfOrAdmin(
                session.getStudent().getId(), deniedMessage);

        return session;
    }

    private List<Question> loadQuestions(ExamSession session) {
        return sessionQuestionRepository.findBySessionOrderByIdAsc(session)
                .stream()
                .map(ExamSessionQuestion::getQuestion)
                .toList();
    }

    private ExamStartResponseDto toStartResponse(
            ExamSession session,
            List<Question> questions,
            LocalDateTime now
    ) {
        return new ExamStartResponseDto(
                session.getId(),
                session.getStartedAt(),
                session.getEndsAt(),
                remainingSeconds(session, now),
                questions.stream().map(QuestionResponseDto::from).toList()
        );
    }

    private boolean isPastDeadline(ExamSession session, LocalDateTime now) {
        return session.getEndsAt() == null
                || now.isAfter(session.getEndsAt().plusSeconds(submitGraceSeconds));
    }

    private static long remainingSeconds(ExamSession session, LocalDateTime now) {
        if (session.getStatus() != ExamStatus.ACTIVE || session.getEndsAt() == null) {
            return 0;
        }

        return Math.max(0, Duration.between(now, session.getEndsAt()).getSeconds());
    }

    private static boolean isCorrect(Question question, String selected) {
        return question.getCorrectAnswer() != null
                && question.getCorrectAnswer().equalsIgnoreCase(selected);
    }
}
