package com.ilgarscode.edurank.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ilgarscode.edurank.entity.ExamSession;
import com.ilgarscode.edurank.entity.ExamStatus;
import com.ilgarscode.edurank.entity.Question;
import com.ilgarscode.edurank.repository.ExamSessionRepository;
import com.ilgarscode.edurank.repository.QuestionRepository;
import com.ilgarscode.edurank.service.ExamService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end tests through HTTP, security and the database (H2).
 * The admin account is created by AdminBootstrap from the test properties.
 */
@SpringBootTest
@AutoConfigureMockMvc
class EdurankApiIntegrationTest {

    private static final AtomicInteger FIN_SEQUENCE = new AtomicInteger(100000);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private ExamSessionRepository examSessionRepository;

    @Autowired
    private ExamService examService;

    @BeforeEach
    void ensureQuestions() {
        if (questionRepository.count() >= 5) {
            return;
        }

        for (int i = 1; i <= 5; i++) {
            Question question = new Question();
            question.setSubject("Math");
            question.setText("Question " + i);
            question.setOptionA("a");
            question.setOptionB("b");
            question.setOptionC("c");
            question.setOptionD("d");
            question.setCorrectAnswer("A");
            questionRepository.save(question);
        }
    }

    // ------------------------------------------------------------------
    // Registration and login
    // ------------------------------------------------------------------

    @Test
    void registrationReturnsCreatedWithoutPassword() throws Exception {
        String fin = nextFin();

        perform(post("/api/students/register"), registerBody(fin))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(fin))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void invalidRegistrationReturnsFieldErrors() throws Exception {
        Map<String, Object> body = Map.of(
                "id", "TOO-LONG-FIN",
                "name", "",
                "surname", "Doe",
                "email", "not-an-email",
                "password", "123"
        );

        perform(post("/api/students/register"), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.id").exists())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void loginErrorsDoNotRevealWhetherEmailExists() throws Exception {
        String fin = nextFin();
        perform(post("/api/students/register"), registerBody(fin));

        String wrongPassword = perform(post("/api/auth/login"),
                Map.of("email", email(fin), "password", "wrong-password"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        String unknownEmail = perform(post("/api/auth/login"),
                Map.of("email", "nobody@test.local", "password", "wrong-password"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        assertThat(json(wrongPassword).get("message"))
                .isEqualTo(json(unknownEmail).get("message"));
    }

    // ------------------------------------------------------------------
    // Access control
    // ------------------------------------------------------------------

    @Test
    void requestsWithoutValidTokenAreUnauthorized() throws Exception {
        mockMvc.perform(get("/api/exam/history"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/exam/history")
                        .header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyAdminCanListUsers() throws Exception {
        String student = registerAndLogin(nextFin());
        String admin = adminToken();

        mockMvc.perform(get("/api/students").header("Authorization", bearer(student)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/students").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void studentCanReadMajorsButNotManageThem() throws Exception {
        String student = registerAndLogin(nextFin());

        mockMvc.perform(get("/api/majors").header("Authorization", bearer(student)))
                .andExpect(status().isOk());

        perform(post("/api/majors").header("Authorization", bearer(student)),
                Map.of("name", "Physics", "quota", 3))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCannotStartAnExam() throws Exception {
        mockMvc.perform(post("/api/exam/start")
                        .header("Authorization", bearer(adminToken())))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------
    // Exam
    // ------------------------------------------------------------------

    @Test
    void examQuestionsDoNotContainCorrectAnswer() throws Exception {
        String token = registerAndLogin(nextFin());

        JsonNode start = startExam(token);

        assertThat(start.get("questions")).isNotEmpty();
        start.get("questions").forEach(q ->
                assertThat(q.has("correctAnswer")).isFalse());

        mockMvc.perform(get("/api/exam/window/" + start.get("sessionId").asLong())
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].correctAnswer").doesNotExist());
    }

    @Test
    void secondStartResumesTheActiveSession() throws Exception {
        String token = registerAndLogin(nextFin());

        long first = startExam(token).get("sessionId").asLong();
        long second = startExam(token).get("sessionId").asLong();

        assertThat(second).isEqualTo(first);
    }

    @Test
    void studentCannotSubmitAnotherStudentsSession() throws Exception {
        String owner = registerAndLogin(nextFin());
        String other = registerAndLogin(nextFin());

        long sessionId = startExam(owner).get("sessionId").asLong();

        perform(post("/api/exam/submit/" + sessionId).header("Authorization", bearer(other)),
                Map.of("answers", Map.of()))
                .andExpect(status().isForbidden());
    }

    @Test
    void submitScoresPercentageAndBlocksRetake() throws Exception {
        String fin = nextFin();
        String token = registerAndLogin(fin);

        JsonNode start = startExam(token);
        long sessionId = start.get("sessionId").asLong();

        Map<String, String> answers = new HashMap<>();
        start.get("questions").forEach(q -> answers.put(q.get("id").asText(), "A"));

        perform(post("/api/exam/submit/" + sessionId).header("Authorization", bearer(token)),
                Map.of("answers", answers))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(100))
                .andExpect(jsonPath("$.passed").value(true));

        mockMvc.perform(post("/api/exam/start").header("Authorization", bearer(token)))
                .andExpect(status().isConflict());

        // These endpoints used to return invalid, infinitely nested JSON.
        mockMvc.perform(get("/api/exam/history").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(fin))
                .andExpect(jsonPath("$[0].score").value(100));

        mockMvc.perform(get("/api/exam/review/" + sessionId).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].correct").value(true));
    }

    @Test
    void invalidAnswerLetterIsRejected() throws Exception {
        String token = registerAndLogin(nextFin());
        long sessionId = startExam(token).get("sessionId").asLong();

        perform(post("/api/exam/submit/" + sessionId).header("Authorization", bearer(token)),
                Map.of("answers", Map.of("1", "E")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void expiredExamIsClosedAndCannotBeRetaken() throws Exception {
        String fin = nextFin();
        String token = registerAndLogin(fin);
        long sessionId = startExam(token).get("sessionId").asLong();

        expire(sessionId);

        perform(post("/api/exam/submit/" + sessionId).header("Authorization", bearer(token)),
                Map.of("answers", Map.of()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Vaxt bitib"));

        ExamSession session = examSessionRepository.findById(sessionId).orElseThrow();
        assertThat(session.getStatus()).isEqualTo(ExamStatus.FINISHED);
        assertThat(session.getScore()).isZero();

        mockMvc.perform(post("/api/exam/start").header("Authorization", bearer(token)))
                .andExpect(status().isConflict());
    }

    @Test
    void schedulerFinishesAbandonedSession() throws Exception {
        String token = registerAndLogin(nextFin());
        long sessionId = startExam(token).get("sessionId").asLong();

        assertThat(examService.finishIfExpired(sessionId)).isFalse();

        expire(sessionId);

        assertThat(examService.findExpiredSessionIds()).contains(sessionId);
        assertThat(examService.finishIfExpired(sessionId)).isTrue();
        assertThat(examSessionRepository.findById(sessionId).orElseThrow().getStatus())
                .isEqualTo(ExamStatus.FINISHED);
    }

    @Test
    void rankingMasksOtherStudentsFin() throws Exception {
        String fin = nextFin();
        String token = registerAndLogin(fin);
        finishExamWithAllAnswers(registerAndLogin(nextFin()));
        finishExamWithAllAnswers(token);

        String body = mockMvc.perform(get("/api/students/ranking")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        boolean ownFinVisible = false;

        for (JsonNode row : json(body)) {
            String id = row.get("studentId").asText();
            if (id.equals(fin)) {
                ownFinVisible = true;
            } else {
                assertThat(id).contains("*");
            }
        }

        assertThat(ownFinVisible).isTrue();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void finishExamWithAllAnswers(String token) throws Exception {
        JsonNode start = startExam(token);
        Map<String, String> answers = new HashMap<>();
        start.get("questions").forEach(q -> answers.put(q.get("id").asText(), "A"));

        perform(post("/api/exam/submit/" + start.get("sessionId").asLong())
                        .header("Authorization", bearer(token)),
                Map.of("answers", answers))
                .andExpect(status().isOk());
    }

    private void expire(long sessionId) {
        ExamSession session = examSessionRepository.findById(sessionId).orElseThrow();
        session.setEndsAt(LocalDateTime.now().minusMinutes(1));
        examSessionRepository.save(session);
    }

    private JsonNode startExam(String token) throws Exception {
        String body = mockMvc.perform(post("/api/exam/start")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return json(body);
    }

    private String registerAndLogin(String fin) throws Exception {
        perform(post("/api/students/register"), registerBody(fin))
                .andExpect(status().isCreated());

        return login(email(fin), "password-" + fin);
    }

    private String adminToken() throws Exception {
        return login("admin@test.local", "admin-password");
    }

    private String login(String email, String password) throws Exception {
        String body = perform(post("/api/auth/login"),
                Map.of("email", email, "password", password))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return json(body).get("token").asText();
    }

    private ResultActions perform(
            MockHttpServletRequestBuilder request,
            Object body
    ) throws Exception {
        return mockMvc.perform(request
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private Map<String, Object> registerBody(String fin) {
        return Map.of(
                "id", fin,
                "name", "Test",
                "surname", "Student",
                "email", email(fin),
                "password", "password-" + fin
        );
    }

    private JsonNode json(String body) throws Exception {
        return objectMapper.readTree(body);
    }

    private static String nextFin() {
        return "T" + FIN_SEQUENCE.incrementAndGet();
    }

    private static String email(String fin) {
        return fin.toLowerCase() + "@test.local";
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
