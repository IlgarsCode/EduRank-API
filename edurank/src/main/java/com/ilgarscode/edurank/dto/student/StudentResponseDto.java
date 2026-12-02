package com.ilgarscode.edurank.dto.student;

import com.ilgarscode.edurank.entity.Student;

import java.util.List;

/** Public view of an account. Never contains the password hash. */
public record StudentResponseDto(
        String id,
        String name,
        String surname,
        String email,
        String role,
        Integer score,
        List<String> choices,
        String admittedMajor,
        String status,
        Boolean approved
) {

    public static StudentResponseDto from(Student student) {
        return new StudentResponseDto(
                student.getId(),
                student.getName(),
                student.getSurname(),
                student.getEmail(),
                student.getRole() == null ? null : student.getRole().name(),
                student.getScore(),
                List.copyOf(student.getChoices()),
                student.getAdmittedMajor(),
                student.getStatus() == null ? null : student.getStatus().getLabel(),
                student.getApproved()
        );
    }
}
