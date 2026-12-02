package com.ilgarscode.edurank.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * An account of the system. Despite the name it holds both students and
 * admins (see {@link #role}). The id is the person's FIN code.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Student {

    @Id
    private String id;

    private String name;
    private String surname;

    @Column(unique = true)
    private String email;

    @JsonIgnore
    private String password;

    @Enumerated(EnumType.STRING)
    private Role role;

    private Integer score;

    /** Preferred major names, in priority order (index 0 = first choice). */
    @ElementCollection
    @CollectionTable(
            name = "student_choices",
            joinColumns = @JoinColumn(name = "student_id")
    )
    @Column(name = "choices")
    @OrderColumn(name = "priority")
    private List<String> choices = new ArrayList<>();

    private String admittedMajor;

    @Convert(converter = AdmissionStatusConverter.class)
    private AdmissionStatus status;

    private Boolean approved;

    public String getFullName() {
        return name + " " + surname;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
