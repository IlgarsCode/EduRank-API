package com.ilgarscode.edurank.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/** Closes exam sessions whose time ran out without a submission. */
@Service
public class ExamSchedulerService {

    private static final Logger log =
            LoggerFactory.getLogger(ExamSchedulerService.class);

    private final ExamService examService;

    public ExamSchedulerService(ExamService examService) {
        this.examService = examService;
    }

    @Scheduled(fixedDelayString = "${app.exam.expiry-check-interval-ms:30000}")
    public void finishExpiredExams() {

        for (Long sessionId : examService.findExpiredSessionIds()) {
            try {
                if (examService.finishIfExpired(sessionId)) {
                    log.info("Exam session {} finished automatically", sessionId);
                }
            } catch (RuntimeException e) {
                log.error("Could not finish exam session {}", sessionId, e);
            }
        }
    }
}
