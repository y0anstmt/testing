package org.example.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * JPA Entity representing a Student.
 * <p>
 * In the Panache REPOSITORY pattern, the entity is a plain JPA class.
 * It does NOT extend PanacheEntity — that would be the Active Record pattern.
 * All database operations live in {@link org.example.repository.StudentRepository}.
 */
@Entity
@Table(name = "students")
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    @Column(nullable = false)
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid address")
    @Column(nullable = false, unique = true)
    private String email;

    @NotNull(message = "Grade is required")
    @Min(value = 0, message = "Grade cannot be less than 0")
    @Max(value = 10, message = "Grade cannot be greater than 10")
    @Column(nullable = false)
    private Integer grade;

    public Student(String name, String email, Integer grade) {
        this.name = name;
        this.email = email;
        this.grade = grade;
    }

}

