package com.ilgarscode.edurank.exception;

/**
 * Thrown when an answer sheet arrives after the exam time is over.
 * The session is closed before this is thrown, so the surrounding
 * transaction must not roll back on it.
 */
public class ExamTimeExpiredException extends BadRequestException {

    public ExamTimeExpiredException() {
        super("Vaxt bitib");
    }
}
