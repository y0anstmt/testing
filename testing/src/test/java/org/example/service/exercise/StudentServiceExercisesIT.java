package org.example.service.exercise;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.example.entity.Student;
import org.example.infrastructure.PostgreSQLTestResource;
import org.example.repository.StudentRepository;
import org.example.service.StudentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

/**
 * ============================================================
 * INTEGRATION TEST EXERCISES — Quarkus + Testcontainers
 * ============================================================
 * These exercises use a REAL PostgreSQL database (Testcontainers).
 * The full Quarkus CDI context is started for every test class run.
 *
 * Unlike unit tests, there are NO mocks here — every bean is real.
 * This means you interact with actual business logic AND a real database,
 * making failures meaningful and assertions trustworthy.
 *
 * Differences from unit tests (keep these in mind):
 *  - Tests are SLOWER (Docker must start, Quarkus must boot).
 *  - You interact with a REAL database — assertions on repository
 *    counts prove that data was actually written or rolled back.
 *  - Business logic and database constraints are both exercised.
 *
 * Read the Javadoc above every test, then replace every "// TODO"
 * comment with working code.
 * ============================================================
 */
@QuarkusTest
@WithTestResource(PostgreSQLTestResource.class)
class StudentServiceExercisesIT {

    /** Real service bean. */
    @Inject
    StudentService studentService;

    /** Real repository — use it to seed data and assert DB state. */
    @Inject
    StudentRepository studentRepository;


    /** Reset the database before every test to guarantee isolation. */
    @BeforeEach
    @Transactional
    void setUp() {
        studentRepository.deleteAll();
    }

    // ================================================================
    // EXERCISE 1 ⭐⭐ — Transaction ROLLBACK on RuntimeException
    // ================================================================
    /**
     * CONCEPT: When a @Transactional method throws an unchecked exception
     * (RuntimeException or any subclass), the JTA transaction manager
     * ROLLS BACK the transaction automatically. Any database writes that
     * happened before the exception are undone — the DB is unchanged.
     *
     * We test this directly with QuarkusTransaction.requiringNew(), which
     * opens a real JTA transaction. We persist a student inside it and then
     * throw a RuntimeException — simulating what happens inside any
     * @Transactional service method that fails after a write.
     *
     * No mocks needed: this exercises the JTA layer itself, not a specific
     * service method. The transaction rollback is a guarantee of the
     * container, and this test verifies it works as documented.
     *
     * SCENARIO:
     *   1. Open a new JTA transaction (QuarkusTransaction.requiringNew())
     *   2. persist(student) — written to DB but NOT yet committed
     *   3. throw new RuntimeException("forced rollback")
     *   → Transaction ROLLS BACK → student is NOT in the DB
     *
     * WHAT TO IMPLEMENT:
     * 1. Wrap persist + throw inside QuarkusTransaction.requiringNew().run(...)
     *      assertThrows(RuntimeException.class, () ->
     *          QuarkusTransaction.requiringNew().run(() -> {
     *              studentRepository.persist(student);
     *              throw new RuntimeException("forced rollback");
     *          })
     *      );
     * 2. Assert that studentRepository.count() is 0 (rollback happened)
     *      assertEquals(0, studentRepository.count());
     */
    @Test
    @DisplayName("Exercise 1 ⭐⭐ | given a RuntimeException thrown mid-transaction, when the transaction ends, then it rolls back and the student is NOT in the DB")
    void exercise1_givenRuntimeExceptionMidTransaction_whenTransactionEnds_thenRollsBackAndStudentNotPersisted() {
        // Given
        Student student = new Student("Alice Johnson", "alice@school.com", 9);

        assertThrows(RuntimeException.class, () ->
            QuarkusTransaction.requiringNew().run(() -> {
                studentRepository.persist(student);
                throw new RuntimeException("forced rollback");
            })
        );
        // When / Then
        // TODO 1: use QuarkusTransaction.requiringNew().run(() -> { ... }) to:
        //         a) persist the student
        //         b) throw new RuntimeException("forced rollback")
        //         wrap the whole thing in assertThrows(RuntimeException.class, ...)

        assertEquals(0, studentRepository.count());
        // TODO 2: assert that studentRepository.count() is 0 (the rollback removed the write)

    }

    // ================================================================
    // EXERCISE 2 ⭐ — Custom repository query: findByGrade()
    // ================================================================
    /**
     * CONCEPT: Custom repository methods like findByGrade() execute real
     * database queries. Unit tests CANNOT verify that the JPQL/SQL is
     * correct — only an integration test can do that by using a real DB.
     *
     * SCENARIO:
     * - 3 students are saved with grades 9, 7, and 9 respectively.
     * - findByGrade(9) should return exactly 2 students.
     * - The student with grade 7 must NOT appear in the results.
     *
     * WHAT TO IMPLEMENT:
     * 1. Call studentRepository.findByGrade(9) and store the result
     * 2. Assert the result list has exactly 2 elements
     * 3. Assert every element in the result has grade == 9
     * 4. Assert "Bob" is NOT in the result (he has grade 7)
     *      assertTrue(result.stream().noneMatch(s -> s.getName().equals("Bob")));
     */
    @Test
    @DisplayName("Exercise 2 ⭐ | given students with different grades, when findByGrade(9), then returns only the grade-9 students")
    void exercise2_givenStudentsWithDifferentGrades_whenFindByGrade9_thenReturnsOnlyGrade9Students() {
        // Given
        saveStudentInDb("Alice", "alice@school.com", 9);
        saveStudentInDb("Bob",   "bob@school.com",   7);
        saveStudentInDb("Carol", "carol@school.com", 9);

        // When
        // TODO 1: call studentRepository.findByGrade(9) and store it in a List<Student>
        List<Student> result = studentRepository.findByGrade(9);

        // Then
        // TODO 2: assert the list contains exactly 2 students
        assertEquals(2, result.size());


        // TODO 3: assert every student in the list has grade 9
        //   HINT: result.forEach(s -> assertEquals(9, s.getGrade()));
        result.forEach(s -> assertEquals(9, s.getGrade()));


        // TODO 4: assert "Bob" is NOT in the list
        assertTrue(result.stream().noneMatch(s->s.getName().equals("Bob")));
    }

    // ================================================================
    // EXERCISE 3 ⭐⭐ — Custom repository query: findByNameContaining()
    // ================================================================
    /**
     * CONCEPT: findByNameContaining() uses a JPQL LOWER(...) LIKE LOWER(...)
     * expression for case-insensitive search. This can only be validated
     * with a real database — a unit test with a mock cannot verify the SQL.
     *
     * SCENARIO:
     * - "Alice Johnson"  and  "ALICE COOPER"  should both match the term "alice"
     * - "Bob Smith" must NOT match
     *
     * WHAT TO IMPLEMENT:
     * 1. Call studentRepository.findByNameContaining("alice") (lowercase search)
     * 2. Assert the result contains exactly 2 students
     * 3. Assert "Bob Smith" is NOT in the results
     * 4. BONUS: also try "ALICE" (uppercase) — the result should be the same
     */
    @Test
    @DisplayName("Exercise 3 ⭐⭐ | given mixed-case names, when findByNameContaining(\"alice\"), then returns both Alice students case-insensitively")
    void exercise3_givenMixedCaseNames_whenFindByNameContaining_thenReturnsCaseInsensitiveMatches() {
        // Given
        saveStudentInDb("Alice Johnson", "alice@school.com",   9);
        saveStudentInDb("ALICE COOPER",  "cooper@school.com",  7);
        saveStudentInDb("Bob Smith",     "bob@school.com",     8);

        // When
        // TODO 1: call studentRepository.findByNameContaining("alice")
        List<Student> result = studentRepository.findByNameContaining("alice");

        // Then
        // TODO 2: assert the result size is 2
        assertEquals(2, result.size());

        // TODO 3: assert that "Bob Smith" is NOT in the results
        assertTrue(result.stream().noneMatch(s->s.getName().equals("Bob")));

        // TODO 4 (BONUS): call findByNameContaining("ALICE") and assert it also returns 2 results
        List<Student> uppercaseResult = studentRepository.findByNameContaining("ALICE");
        assertEquals(2, uppercaseResult.size());
    }

    // ================================================================
    // EXERCISE 4 ⭐ — Boundary values: grade 0 and grade 10 are valid
    // ================================================================
    /**
     * CONCEPT: Boundary value testing checks the edges of valid input ranges.
     * The Student entity allows grades from 0 to 10 (@Min(0) @Max(10)).
     * Testing the exact boundary values (0 and 10) ensures the validation
     * constraints are configured correctly in both directions.
     *
     * SCENARIO: create two students — one with grade 0, one with grade 10.
     * Both must persist successfully. Verify the exact values are stored.
     *
     * WHAT TO IMPLEMENT:
     * 1. Call studentService.createStudent() for both students
     * 2. Assert studentRepository.count() equals 2
     * 3. Assert the grade-0 student is actually in the DB with grade 0
     *      Optional<Student> fromDb = studentRepository.findByEmail("zero@school.com");
     *      assertTrue(fromDb.isPresent());
     *      assertEquals(0, fromDb.get().getGrade());
     * 4. Do the same for the grade-10 student
     */
    @Transactional
    @Test
    @DisplayName("Exercise 4 ⭐ | given boundary grade values 0 and 10, when createStudent, then both are persisted with the correct grades")
    void exercise4_givenBoundaryGradeValues_whenCreateStudent_thenBothPersistedSuccessfully() {
        // Given
        Student gradeZero = new Student("Grade Zero Student", "zero@school.com",  0);
        Student gradeTen  = new Student("Grade Ten Student",  "ten@school.com",  10);

        // When
        // TODO 1: call studentService.createStudent() for gradeZero
        studentRepository.persist(gradeZero);


        // TODO 2: call studentService.createStudent() for gradeTen
        studentRepository.persist(gradeTen);

        // Then
        // TODO 3: assert that studentRepository.count() equals 2
        assertEquals(2, studentRepository.count());

        // TODO 4: load the grade-0 student from the DB and assert grade == 0
        //   HINT: studentRepository.findByEmail("zero@school.com")
        assertEquals(0,studentRepository.findByEmail("zero@school.com").get().getGrade());


        // TODO 5: load the grade-10 student from the DB and assert grade == 10
        assertEquals(10,studentRepository.findByEmail("ten@school.com").get().getGrade());
    }

    // ================================================================
    // EXERCISE 5 ⭐⭐ — Business rule: duplicate email is rejected
    // ================================================================
    /**
     * CONCEPT: The integration test verifies the full enforcement of
     * business rules end-to-end. After a failed createStudent() due to a
     * duplicate email, the database must remain exactly as it was before
     * the attempt (exactly 1 row — the original).
     *
     * This is stronger than the unit test equivalent: here you confirm
     * the row count AND that the original student's data is unchanged.
     *
     * WHAT TO IMPLEMENT:
     * 1. Assert that IllegalArgumentException is thrown when creating a duplicate
     * 2. Assert that studentRepository.count() is still 1
     * 3. Assert that the original student still has name "Original Alice"
     *      Student inDb = studentRepository.findByEmail("shared@school.com").orElseThrow();
     *      assertEquals("Original Alice", inDb.getName());
     */
    @Test
    @DisplayName("Exercise 5 ⭐⭐ | given an existing student, when creating another with the same email, then exception is thrown and DB is unchanged")
    void exercise5_givenExistingStudent_whenCreatingWithSameEmail_thenExceptionThrownAndDbUnchanged() {
        // Given — persist original directly into DB (bypassing service)
        saveStudentInDb("Original Alice", "shared@school.com", 9);
        Student duplicate = new Student("Duplicate Alice", "shared@school.com", 7);

        // When / Then
        // TODO 1: assert that IllegalArgumentException is thrown when creating the duplicate
        assertThrows(IllegalArgumentException.class, () -> studentService.createStudent(duplicate));

        // TODO 2: assert that studentRepository.count() is still 1
        assertEquals(1, studentRepository.count());

        // TODO 3: load the student from the DB and assert their name is still "Original Alice"
        Student inDb = studentRepository.findByEmail("shared@school.com").orElseThrow();
        assertEquals("Original Alice", inDb.getName());

    }

    // ================================================================
    // EXERCISE 6 ⭐⭐⭐ — Idempotency: calling updateStudent twice is safe
    // ================================================================
    /**
     * CONCEPT: An idempotent operation produces the same final state no matter
     * how many times it is applied. Calling updateStudent() with the same payload
     * twice should leave exactly ONE row in the DB with the updated values.
     *
     * This exercises your understanding of Panache's "dirty tracking":
     * Hibernate detects that the second update makes no changes and issues
     * no extra SQL — but the test should still pass cleanly.
     *
     * WHAT TO IMPLEMENT:
     * 1. Call studentService.updateStudent() twice with the same updatePayload
     * 2. Assert studentRepository.count() is still 1
     * 3. Load the student from the DB and assert all fields reflect the update:
     *    name == "New Name", email == "new@school.com", grade == 8
     */
    @Test
    @DisplayName("Exercise 6 ⭐⭐⭐ | given a student, when updateStudent is called twice with the same data, then DB reflects the update and row count stays at 1")
    void exercise6_givenStudent_whenUpdateCalledTwiceWithSameData_thenDbReflectsUpdateAndCountIsStillOne() {
        // Given
        Student saved = saveStudentInDb("Old Name", "old@school.com", 5);
        Student updatePayload = new Student("New Name", "new@school.com", 8);

        // When
        // TODO 1: call studentService.updateStudent(saved.getId(), updatePayload) — first time
        studentService.updateStudent(saved.getId(), updatePayload);

        // TODO 2: call studentService.updateStudent(saved.getId(), updatePayload) — second time (same payload)
        studentService.updateStudent(saved.getId(), updatePayload);

        // Then
        // TODO 3: assert studentRepository.count() is 1
        assertEquals(1, studentRepository.count());

        // TODO 4: load the student from DB using studentRepository.findById(saved.getId())
        //         and assert name == "New Name", email == "new@school.com", grade == 8
        Student inDb = studentRepository.findById(saved.getId());
        assertNotNull(inDb);
        assertEquals("New Name", inDb.getName());
    }

    // ================================================================
    //  Helper — insert a student directly into the DB, bypassing the service
    // ================================================================
    /**
     * Use this in the Given step of any test that is NOT testing createStudent().
     * Direct insertion guarantees the test does NOT depend on createStudent()
     * working correctly — each test stays focused on one thing.
     */
    private Student saveStudentInDb(String name, String email, int grade) {
        var student = new Student(name, email, grade);
        QuarkusTransaction.requiringNew().run(() -> studentRepository.persist(student));
        return student;
    }
}

