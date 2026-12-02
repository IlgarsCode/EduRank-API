package com.ilgarscode.edurank.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String subject;
    private String text;

    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;

    /** One of A, B, C, D. Never sent to students. */
    private String correctAnswer;
}
