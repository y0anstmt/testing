package org.example.service;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.example.entity.Student;
import org.example.infrastructure.PostgreSQLTestResource;
import org.example.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ==============================================================
 * INTEGRATION TEST — SERVICE LAYER
 * ==============================================================
 * What is this integration test?
 * -> Tests the SERVICE layer together with a REAL database:
 * StudentService -> StudentRepository -> PostgreSQL (Testcontainers)
 * -> There is NO HTTP layer involved — methods are called directly.
 * -> Uses a REAL PostgreSQL database (via Testcontainers).
 * -> Slower than unit tests — Docker container must start.
 * -> No mocking — everything is real (repository, DB, notifications).
 * --------------------------------------------------------------
 * Key annotations:
 *
 * @QuarkusTest - starts the full Quarkus CDI context
 * @WithTestResource - starts a PostgreSQL Docker container
 * before any test runs
 * @Inject - injects real CDI beans (no mocks)
 * ==============================================================
 */
@QuarkusTest
@WithTestResource(PostgreSQLTestResource.class)
class StudentServiceIT {

    @Inject
    StudentService studentService;

    @Inject
    StudentRepository studentRepository;

    /**
     * Reset the database before every test to guarantee test isolation.
     * Each test starts with a completely empty students table.
     */
    @BeforeEach
    @Transactional
    void setUp() {
        studentRepository.deleteAll();
    }

    // =================================================================
    //  createStudent()
    // =================================================================

    @Test
    @DisplayName("given valid student, when createStudent, then student is persisted and returned")
    void givenValidStudent_whenCreateStudent_thenStudentIsPersistedAndReturned() {
        // Given
        Student student = new Student("Alice Johnson", "alice@school.com", 9);

        // When
        Student created = studentService.createStudent(student);

        // Then — returned object is populated
        assertNotNull(created.getId());
        assertEquals("Alice Johnson", created.getName());
        assertEquals("alice@school.com", created.getEmail());
        assertEquals(9, created.getGrade());

        // Then — row is actually in the database
        Student fromDb = studentRepository.findById(created.getId());
        assertNotNull(fromDb);
        assertEquals("Alice Johnson", fromDb.getName());
        assertEquals("alice@school.com", fromDb.getEmail());
        assertEquals(9, fromDb.getGrade());
    }

    @Test
    @DisplayName("given duplicate email, when createStudent, then throws IllegalArgumentException and only one row exists")
    void givenDuplicateEmail_whenCreateStudent_thenThrowsIllegalArgumentException() {
        // Given — first student is already in the DB
        saveStudentInDb("Alice Johnson", "duplicate@school.com", 9);

        Student duplicate = new Student("Alice Copy", "duplicate@school.com", 7);

        // When / Then — service must reject the duplicate
        assertThrows(
                IllegalArgumentException.class,
                () -> studentService.createStudent(duplicate)
        );

        // Then — DB still holds exactly one row (the original)
        assertEquals(1, studentRepository.count());
    }

    // =================================================================
    //  getAllStudents()
    // =================================================================

    @Test
    @DisplayName("given students exist, when getAllStudents, then returns all students")
    void givenStudentsExist_whenGetAllStudents_thenReturnsAllStudents() {
        // Given
        saveStudentInDb("Bob Smith", "bob@school.com", 8);
        saveStudentInDb("Carol White", "carol@school.com", 10);

        // When
        List<Student> result = studentService.getAllStudents();

        // Then
        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(s -> s.getEmail().equals("bob@school.com")));
        assertTrue(result.stream().anyMatch(s -> s.getEmail().equals("carol@school.com")));
    }

    @Test
    @DisplayName("given no students exist, when getAllStudents, then returns empty list")
    void givenNoStudents_whenGetAllStudents_thenReturnsEmptyList() {
        // Given — database is empty (cleaned in @BeforeEach)

        // When
        List<Student> result = studentService.getAllStudents();

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // =================================================================
    //  getStudentById()
    // =================================================================

    @Test
    @DisplayName("given student exists, when getStudentById, then returns the student")
    void givenStudentExists_whenGetStudentById_thenReturnsStudent() {
        // Given
        Student saved = saveStudentInDb("Dave Brown", "dave@school.com", 7);

        // When
        Optional<Student> result = studentService.getStudentById(saved.getId());

        // Then
        assertTrue(result.isPresent());
        assertEquals("Dave Brown", result.get().getName());
        assertEquals("dave@school.com", result.get().getEmail());
        assertEquals(7, result.get().getGrade());
    }

    @Test
    @DisplayName("given student does not exist, when getStudentById, then returns empty Optional")
    void givenStudentDoesNotExist_whenGetStudentById_thenReturnsEmptyOptional() {
        // Given — no student with this id

        // When
        Optional<Student> result = studentService.getStudentById(9999L);

        // Then
        assertTrue(result.isEmpty());
    }

    // =================================================================
    //  updateStudent()
    // =================================================================

    @Test
    @DisplayName("given student exists, when updateStudent, then returns updated student and DB row is changed")
    void givenStudentExists_whenUpdateStudent_thenReturnsUpdatedStudentAndDbRowIsChanged() {
        // Given
        Student saved = saveStudentInDb("Eve Davis", "eve@school.com", 6);
        Student updatedData = new Student("Eve Davis Updated", "eve.updated@school.com", 8);

        // When
        Optional<Student> result = studentService.updateStudent(saved.getId(), updatedData);

        // Then
        // returned value reflects the update
        assertTrue(result.isPresent());
        assertEquals("Eve Davis Updated", result.get().getName());
        assertEquals("eve.updated@school.com", result.get().getEmail());
        assertEquals(8, result.get().getGrade());

        // DB row was actually modified (not just the in-memory object)
        Student fromDb = studentRepository.findById(saved.getId());
        assertNotNull(fromDb);
        assertEquals("Eve Davis Updated", fromDb.getName());
        assertEquals("eve.updated@school.com", fromDb.getEmail());
        assertEquals(8, fromDb.getGrade());
    }

    @Test
    @DisplayName("given student does not exist, when updateStudent, then returns empty Optional")
    void givenStudentDoesNotExist_whenUpdateStudent_thenReturnsEmptyOptional() {
        // Given — no student with this id
        Student updatedData = new Student("Ghost", "ghost@school.com", 5);

        // When
        Optional<Student> result = studentService.updateStudent(9999L, updatedData);

        // Then
        assertTrue(result.isEmpty());
    }

    // =================================================================
    //  deleteStudent()
    // =================================================================

    @Test
    @DisplayName("given student exists, when deleteStudent, then returns true and student is removed from DB")
    void givenStudentExists_whenDeleteStudent_thenReturnsTrueAndStudentRemovedFromDb() {
        // Given
        Student saved = saveStudentInDb("Frank Miller", "frank@school.com", 5);

        // When
        boolean deleted = studentService.deleteStudent(saved.getId());

        // Then — service reports success
        assertTrue(deleted);

        // Then — row is physically gone from the database
        assertTrue(studentRepository.findByIdOptional(saved.getId()).isEmpty());
        assertEquals(0, studentRepository.count());
    }

    @Test
    @DisplayName("given student does not exist, when deleteStudent, then returns false")
    void givenStudentDoesNotExist_whenDeleteStudent_thenReturnsFalse() {
        // Given — no student with this id

        // When
        boolean deleted = studentService.deleteStudent(9999L);

        // Then
        assertFalse(deleted);
    }

    // =================================================================
    //  Helpers
    // =================================================================

    /**
     * Inserts a student directly into the database, bypassing the service layer.
     * Use this in the Given step when the service method under test is NOT createStudent(),
     * so the test does not depend on createStudent() working correctly.
     *
     * @return the persisted Student with its generated ID populated.
     */
    private Student saveStudentInDb(String name, String email, int grade) {
        var student = new Student(name, email, grade);
        QuarkusTransaction.requiringNew().run(() ->
                studentRepository.persist(student)
        );

        return student;
    }
}

