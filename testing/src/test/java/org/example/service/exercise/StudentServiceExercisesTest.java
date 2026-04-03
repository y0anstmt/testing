package org.example.service.exercise;

import org.example.entity.Student;
import org.example.repository.StudentRepository;
import org.example.service.StudentNotificationService;
import org.example.service.StudentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.atMost;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * ============================================================
 * UNIT TEST EXERCISES — Mockito Concepts
 * ============================================================
 * Work through each exercise in order. Each one introduces a new
 * Mockito concept. Read the Javadoc above every test, then replace
 * every "// TODO" comment with working code.
 *
 * Run the tests after implementing each exercise to check your work.
 * An unimplemented test passes trivially — it only starts failing
 * (correctly) once you add the assertions.
 * ============================================================
 */
@ExtendWith(MockitoExtension.class)
class StudentServiceExercisesTest {

    @Mock
    StudentRepository studentRepository;

    @Mock
    StudentNotificationService notificationService;

    @InjectMocks
    StudentService studentService;

    // ================================================================
    // EXERCISE 1 ⭐ — doThrow(): stub a VOID method to throw
    // ================================================================
    /**
     * CONCEPT: persist() returns void, so the usual when(mock.method()).thenThrow()
     * syntax does NOT compile — you cannot call a void method in a fluent chain.
     * Instead use doThrow().when(mock).voidMethod(), which is Mockito's solution
     * for stubbing void methods.
     *
     * SCENARIO:
     * - findByEmail() returns empty (no duplicate) — passes the business rule
     * - persist()     throws RuntimeException   — simulates a DB failure
     * - sendWelcomeEmail() must NEVER be called  — exception stops execution
     *
     * WHAT TO IMPLEMENT:
     * 1. Stub persist() to throw RuntimeException("DB connection lost")
     *      doThrow(new RuntimeException("DB connection lost")).when(studentRepository).persist(any(Student.class));
     * 2. Assert that RuntimeException is thrown when createStudent() is called
     *      assertThrows(RuntimeException.class, () -> studentService.createStudent(student));
     * 3. Verify sendWelcomeEmail() was NEVER called
     *      verify(notificationService, never()).sendWelcomeEmail(anyString(), anyString());
     */
    @Test
    @DisplayName("Exercise 1 ⭐ | given persist() throws RuntimeException, when createStudent, then exception propagates and notification is never sent")
    void exercise1_givenPersistThrows_whenCreateStudent_thenExceptionPropagatesAndNotificationNeverSent() {
        // Given
        Student student = new Student("Alice", "alice@test.com", 9);
//        when(studentRepository.findByEmail("alice@test.com")).thenReturn(Optional.empty());
        // TODO 1: stub studentRepository.persist(any(Student.class)) to throw RuntimeException("DB connection lost")
        doThrow(new RuntimeException("DB connection lost")).when(studentRepository).persist(any(Student.class));

        // When / Then
        // TODO 2: assert that RuntimeException is thrown when studentService.createStudent(student) is called
        assertThrows(RuntimeException.class, () -> studentService.createStudent(student));

        // TODO 3: verify that notificationService.sendWelcomeEmail() was NEVER called
        verify(notificationService, never()).sendWelcomeEmail(toString(), toString());
    }

    // ================================================================
    // EXERCISE 2 ⭐ — thenThrow(): stub a NON-VOID method to throw
    // ================================================================
    /**
     * CONCEPT: For methods that return a value, use the standard
     * when(mock.method()).thenThrow() syntax. This simulates failures
     * that happen BEFORE the main logic (e.g. a DB outage when reading).
     *
     * SCENARIO:
     * - findByEmail() throws RuntimeException — simulates a DB outage
     * - persist() must NEVER be called        — we never got past the check
     *
     * WHAT TO IMPLEMENT:
     * 1. Stub findByEmail(anyString()) to throw RuntimeException("DB unavailable")
     *      when(studentRepository.findByEmail(anyString())).thenThrow(new RuntimeException("DB unavailable"));
     * 2. Assert that RuntimeException is thrown when createStudent() is called
     * 3. Verify that studentRepository.persist() was NEVER called
     *      verify(studentRepository, never()).persist(any(Student.class));
     */
    @Test
    @DisplayName("Exercise 2 ⭐ | given findByEmail() throws RuntimeException, when createStudent, then exception propagates and persist is never called")
    void exercise2_givenFindByEmailThrows_whenCreateStudent_thenExceptionPropagatesAndPersistNeverCalled() {
        // Given
        Student student = new Student("Bob", "bob@test.com", 8);
        // TODO 1: stub studentRepository.findByEmail(anyString()) to throw RuntimeException("DB unavailable")
        when(studentRepository.findByEmail(anyString())).thenThrow(new RuntimeException("DB unavailable"));

        // When / Then
        // TODO 2: assert that RuntimeException is thrown when createStudent() is called
        assertThrows(RuntimeException.class, () -> studentService.createStudent(student));
        // TODO 3: verify that studentRepository.persist() was NEVER called
        assertEquals(studentRepository.count(), 0);
    }

    // ================================================================
    // EXERCISE 3 ⭐⭐ — InOrder: verify the SEQUENCE of calls
    // ================================================================
    /**
     * CONCEPT: Plain verify() checks that a call happened, but not WHEN relative
     * to other calls. InOrder wraps one or more mocks and lets you assert that
     * interactions happened in a specific order. This is useful when the sequence
     * of side-effects matters for correctness.
     *
     * EXPECTED SEQUENCE inside createStudent():
     *   1. studentRepository.findByEmail()         — duplicate check first
     *   2. studentRepository.persist()             — then save
     *   3. notificationService.sendWelcomeEmail()  — only after a successful save
     *
     * WHAT TO IMPLEMENT (in the // Then block):
     * 1. Create an InOrder verifier covering both mocks
     *      InOrder inOrder = inOrder(studentRepository, notificationService);
     * 2. Verify findByEmail was the first call
     *      inOrder.verify(studentRepository).findByEmail("carol@test.com");
     * 3. Verify persist was next
     *      inOrder.verify(studentRepository).persist(any(Student.class));
     * 4. Verify sendWelcomeEmail was last
     *      inOrder.verify(notificationService).sendWelcomeEmail("carol@test.com", "Carol");
     */
    @Test
    @DisplayName("Exercise 3 ⭐⭐ | given valid student, when createStudent, then dependencies are called in the correct order")
    void exercise3_givenValidStudent_whenCreateStudent_thenDependenciesCalledInCorrectOrder() {
        // Given
        Student student = new Student("Carol", "carol@test.com", 7);
        when(studentRepository.findByEmail("carol@test.com")).thenReturn(Optional.empty());
        doNothing().when(studentRepository).persist(any(Student.class));

        // When
        studentService.createStudent(student);

        // Then
        // TODO 1: create an InOrder verifier covering studentRepository and notificationService
        InOrder inOrder = Mockito.inOrder(studentRepository,notificationService);

        // TODO 2: verify findByEmail("carol@test.com") was called FIRST on studentRepository
       inOrder.verify(studentRepository).findByEmail("carol@test.com");

        // TODO 3: verify persist(any(Student.class)) was called SECOND on studentRepository
       inOrder.verify(studentRepository).persist(any(Student.class));

        // TODO 4: verify sendWelcomeEmail("carol@test.com", "Carol") was called LAST on notificationService
        inOrder.verify(notificationService).sendWelcomeEmail("carol@test.com", "Carol");
    }

    // ================================================================
    // EXERCISE 4 ⭐⭐ — @Captor: annotation shorthand for ArgumentCaptor
    // ================================================================
    /**
     * CONCEPT: Declaring an ArgumentCaptor as a @Captor field is shorthand for
     * calling ArgumentCaptor.forClass(). MockitoExtension initialises it before
     * each test — no manual construction needed. Use it exactly like a regular
     * ArgumentCaptor: pass captor.capture() inside verify(), then call getValue().
     *
     * The @Captor field (idCaptor) is already declared below this comment.
     * You only need to implement the Then section of the test.
     *
     * WHAT TO IMPLEMENT:
     * 1. Verify findByIdOptional was called, capturing the id argument
     *      verify(studentRepository).findByIdOptional(idCaptor.capture());
     * 2. Assert the captured value equals 42L
     *      assertEquals(42L, idCaptor.getValue());
     */
    @Captor
    ArgumentCaptor<Long> idCaptor;

    @Test
    @DisplayName("Exercise 4 ⭐⭐ | given updateStudent called with id 42, when verifying, then @Captor captures the correct id")
    void exercise4_givenUpdateCalledWithId42_whenUpdateStudent_thenCaptorCaptures42() {
        // Given
        Student existing = new Student(42L, "Dana", "dana@test.com", 6);
        Student updates = new Student("Dana Updated", "dana.new@test.com", 8);
        when(studentRepository.findByIdOptional(42L)).thenReturn(Optional.of(existing));

        // When
        studentService.updateStudent(42L, updates);

        // Then
        // TODO 1: verify findByIdOptional was called and capture the argument with idCaptor
        verify(studentRepository).findByIdOptional( idCaptor.capture());

        // TODO 2: assert that idCaptor.getValue() equals 42L
       assertEquals(42L,idCaptor.getValue());
    }

    // ================================================================
    // EXERCISE 5 ⭐⭐ — times(n), atLeast(n): verify call COUNT
    // ================================================================
    /**
     * CONCEPT: The second argument to verify() is a VerificationMode.
     *   times(n)     — method was called exactly n times
     *   atLeast(n)   — method was called at least n times
     *   atMost(n)    — method was called at most n times
     *   never()      — method was never called (equivalent to times(0))
     *
     * WHAT TO IMPLEMENT:
     * 1. Verify studentRepository.listAll() was called exactly 3 times
     *      verify(studentRepository, times(3)).listAll();
     * 2. Verify studentRepository.findByIdOptional(anyLong()) was called exactly 2 times
     * 3. BONUS: also verify using atLeast(2) and atMost(2) — both should also pass
     */
    @Test
    @DisplayName("Exercise 5 ⭐⭐ | given multiple calls, when getAllStudents×3 and getStudentById×2, then repository methods called the correct number of times")
    void exercise5_givenMultipleCalls_whenCalledSeveralTimes_thenRepositoryMethodsCalledCorrectNumberOfTimes() {
        // Given
        when(studentRepository.listAll()).thenReturn(List.of());
        when(studentRepository.findByIdOptional(anyLong())).thenReturn(Optional.empty());

        // When
        studentService.getAllStudents();
        studentService.getAllStudents();
        studentService.getAllStudents();
        studentService.getStudentById(1L);
        studentService.getStudentById(2L);

        // Then
        // TODO 1: verify studentRepository.listAll() was called exactly 3 times
       verify(studentRepository,times(3)).listAll();

        // TODO 2: verify studentRepository.findByIdOptional(anyLong()) was called exactly 2 times
        verify(studentRepository,times(2)).findByIdOptional(anyLong());

        // TODO 3 (BONUS): re-verify the same methods using atLeast(n) and atMost(n)
        verify(studentRepository,atLeast(3)).listAll();
        verify(studentRepository,atMost(3)).listAll();
    }

    // ================================================================
    // EXERCISE 6 ⭐⭐⭐ — verifyNoMoreInteractions(): catch UNEXPECTED calls
    // ================================================================
    /**
     * CONCEPT: verifyNoMoreInteractions(mock) fails the test if any method was
     * invoked on the mock that was not covered by an earlier verify() call.
     * It protects against accidental extra calls to a dependency that might
     * cause unintended side-effects in production.
     *
     * Use it AFTER all your expected verify() calls. Any unverified invocation
     * will cause the test to fail with a clear error message.
     *
     * WHAT TO IMPLEMENT:
     * 1. Verify findByIdOptional(1L) was called once (standard verify)
     * 2. Assert no other interactions happened on studentRepository
     *      verifyNoMoreInteractions(studentRepository);
     * 3. THINK: why don't we also call verifyNoMoreInteractions(notificationService)?
     *    (Hint: getStudentById never touches notificationService, so it's redundant
     *    but not harmful. In practice, only assert what's meaningful.)
     */
    @Test
    @DisplayName("Exercise 6 ⭐⭐⭐ | given getStudentById is called, when verifying, then no unexpected repository interactions occurred")
    void exercise6_givenGetStudentById_whenVerifying_thenNoUnexpectedRepositoryInteractions() {
        // Given
        when(studentRepository.findByIdOptional(1L)).thenReturn(Optional.empty());

        // When
        studentService.getStudentById(1L);

        // Then
        // TODO 1: verify findByIdOptional(1L) was called exactly once
        verify(studentRepository, times(1)).findByIdOptional(1L);

        // TODO 2: assert there are no MORE interactions on studentRepository
         verifyNoMoreInteractions(studentRepository);
    }

    // ================================================================
    // EXERCISE 7 ⭐⭐⭐ — thenAnswer(): DYNAMIC stub based on input
    // ================================================================
    /**
     * CONCEPT: thenReturn() always gives back the same value regardless of input.
     * thenAnswer() receives the actual invocation and can compute a custom return
     * value dynamically — the most flexible stubbing option.
     *
     * USE CASE: stub findByIdOptional() so that:
     *   - id == 1L  →  returns Optional.of(alice)
     *   - any other id  →  returns Optional.empty()
     *
     * This lets a single stub cover multiple scenarios without chaining
     * multiple when() calls.
     *
     * WHAT TO IMPLEMENT:
     * 1. Stub findByIdOptional(anyLong()) with thenAnswer():
     *      when(studentRepository.findByIdOptional(anyLong())).thenAnswer(invocation -> {
     *          Long id = invocation.getArgument(0);
     *          return id.equals(1L) ? Optional.of(alice) : Optional.empty();
     *      });
     * 2. Assert result1 is present and its name is "Alice"
     * 3. Assert result2 is empty
     */
    @Test
    @DisplayName("Exercise 7 ⭐⭐⭐ | given a dynamic stub, when getStudentById with different ids, then each call returns the appropriate result")
    void exercise7_givenDynamicStub_whenGetStudentByIdWithDifferentIds_thenEachCallReturnsAppropriateResult() {
        // Given
        Student alice = new Student(1L, "Alice", "alice@test.com", 9);
        // TODO 1: stub studentRepository.findByIdOptional(anyLong()) using thenAnswer()
        //         so that id == 1L returns Optional.of(alice) and any other id returns Optional.empty()
       when(studentRepository.findByIdOptional(anyLong())).thenAnswer(invocation -> {
            Long id = invocation.getArgument(0);
            return id.equals(1L) ? Optional.of(alice) : Optional.empty();
        });

        // When
        Optional<Student> result1 = studentService.getStudentById(1L);
        Optional<Student> result2 = studentService.getStudentById(2L);

        // Then
        // TODO 2: assert result1 is present and its name equals "Alice"
        assertTrue(result1.isPresent());
        assertEquals("Alice", result1.get().getName());

        // TODO 3: assert result2 is empty
        assertFalse(result2.isPresent());

    }
}

