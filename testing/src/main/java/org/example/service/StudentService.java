package org.example.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.example.entity.Student;
import org.example.repository.StudentRepository;

import java.util.List;
import java.util.Optional;

/**
 * SERVICE LAYER — contains all business logic.
 * <p>
 * This class sits between the Resource (HTTP) layer and the Repository (DB) layer.
 * It orchestrates use-cases and enforces business rules.
 * <p>
 * Key annotations:
 *
 * @ApplicationScoped — CDI bean, one instance shared across the application.
 * @Transactional — wraps the method in a database transaction.
 * Only needed for write operations (persist, update, delete).
 */
@ApplicationScoped
public class StudentService {

    @Inject
    StudentRepository studentRepository;

    @Inject
    StudentNotificationService notificationService;
    // --------------------------------------------------
    // READ operations (no transaction needed)
    // --------------------------------------------------

    /**
     * Return every student in the database.
     */
    public List<Student> getAllStudents() {
        return studentRepository.listAll();
    }

    /**
     * Find one student by primary key. Returns empty Optional when not found.
     */
    public Optional<Student> getStudentById(Long id) {
        return studentRepository.findByIdOptional(id);
    }

    // --------------------------------------------------
    // WRITE operations (transaction required)
    // --------------------------------------------------

    /**
     * Create a new student.
     * <p>
     * Validation steps (executed in order):
     * 1. Bean Validation — triggers all constraints declared on Student
     * (@Email, @NotBlank, @Min, @Max).  Catches malformed email addresses.
     * 2. Business rule  — the email address must be unique across all students.
     *
     * @throws IllegalArgumentException if validation fails or the email is a duplicate.
     */
    @Transactional
    public Student createStudent(Student student) {
        // email must be unique
        if (studentRepository.findByEmail(student.getEmail()).isPresent()) {
            throw new IllegalArgumentException(
                    "A student with email '" + student.getEmail() + "' already exists.");
        }
        studentRepository.persist(student);
        notificationService.sendWelcomeEmail(student.getEmail(), student.getName());

        return student;
    }

    /**
     * Update an existing student's data.
     *
     * @return the updated student, or empty Optional if the ID was not found.
     */
    @Transactional
    public Optional<Student> updateStudent(Long id, Student updatedData) {
        return studentRepository.findByIdOptional(id)
                .map(existing -> {
                    existing.setName(updatedData.getName());
                    existing.setEmail(updatedData.getEmail());
                    existing.setGrade(updatedData.getGrade());

                    return existing;   // Panache tracks changes automatically (no explicit merge needed)
                });
    }

    /**
     * Delete a student by ID.
     *
     * @return {@code true} if the student existed and was deleted; {@code false} otherwise.
     */
    @Transactional
    public boolean deleteStudent(Long id) {
        return studentRepository.deleteById(id);
    }
}