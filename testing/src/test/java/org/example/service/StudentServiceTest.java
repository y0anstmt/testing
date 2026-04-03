package org.example.service;

import org.example.entity.Student;
import org.example.repository.StudentRepository;
import org.example.util.StudentIdGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.example.service.GradeLabel.EXCELLENT;
import static org.example.service.GradeLabel.FAIL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * What is a unit test?
 * -> Tests ONE class in complete ISOLATION.
 * -> Every dependency is REPLACED by a fake (mock) object.
 * -> No database, no network, no Quarkus context needed.
 * -> Very FAST - runs in milliseconds.
 * Key Mockito concepts shown here:
 *
 * @Mock - creates a fake StudentRepository
 * @Spy - wraps a REAL Validator so genuine @Email
 * constraint logic runs without a container
 * @InjectMocks - injects both the mock and the spy into
 * StudentService via reflection
 * when().thenReturn() - defines what the fake returns
 * verify()     - asserts that a method WAS (or was NOT)
 * called on the mock
 */
@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    /**
     * @Mock creates a Mockito mock: a fake object that records all calls
     * and returns default values (null, 0, empty list, ...) unless stubbed.
     */
    @Mock
    StudentRepository studentRepository;

    /**
     * @Mock for StudentNotificationService so that @InjectMocks injects it
     * into StudentService. All calls to sendWelcomeEmail() in these tests
     * become silent no-ops — we are not verifying notifications here.
     */
    @Mock
    StudentNotificationService notificationService;


    /**
     * @InjectMocks creates a real StudentService and injects
     * ALL @Mock and @Spy fields into it via reflection - no CDI container needed.
     */
    @InjectMocks
    StudentService studentService;


    // =================================================================
    //  getAllStudents()
    // =================================================================
    @Nested
    @DisplayName("getAllStudents()")
    class GetAllStudents {

        @Test
        @DisplayName("given students exist, when getAllStudents, then returns all students")
        void givenStudentsExist_whenGetAllStudents_thenReturnsAllStudents() {
            // Given
            Student alice = new Student(1L, "Alice", "alice@test.com", 9);
            Student bob = new Student(2L, "Bob", "bob@test.com", 8);
            when(studentRepository.listAll()).thenReturn(List.of(alice, bob));

            // When
            List<Student> result = studentService.getAllStudents();

            // Then
            assertNotNull(result);
            assertEquals(2, result.size());
            assertEquals("Alice", result.get(0).getName());
            assertEquals("Bob", result.get(1).getName());
            verify(studentRepository, times(1)).listAll();
        }

        @Test
        @DisplayName("given no students exist, when getAllStudents, then returns empty list")
        void givenNoStudents_whenGetAllStudents_thenReturnsEmptyList() {
            // Given
            when(studentRepository.listAll()).thenReturn(List.of());

            // When
            List<Student> result = studentService.getAllStudents();

            // Then
            assertTrue(result.isEmpty());
            verify(studentRepository).listAll();
        }
    }

    // =================================================================
    //  getStudentById()
    // =================================================================
    @Nested
    @DisplayName("getStudentById()")
    class GetStudentById {

        @Test
        @DisplayName("given student exists, when getStudentById, then returns the student")
        void givenStudentExists_whenGetStudentById_thenReturnsStudent() {
            // Given
            Student alice = new Student(1L, "Alice", "alice@test.com", 9);
            when(studentRepository.findByIdOptional(1L)).thenReturn(Optional.of(alice));

            // When
            Optional<Student> result = studentService.getStudentById(1L);

            // Then
            assertTrue(result.isPresent());
            assertEquals("Alice", result.get().getName());
            assertEquals("alice@test.com", result.get().getEmail());
            verify(studentRepository).findByIdOptional(1L);
        }

        @Test
        @DisplayName("given student does not exist, when getStudentById, then returns empty")
        void givenStudentDoesNotExist_whenGetStudentById_thenReturnsEmpty() {
            // Given
            when(studentRepository.findByIdOptional(99L)).thenReturn(Optional.empty());

            // When
            Optional<Student> result = studentService.getStudentById(99L);

            // Then
            assertFalse(result.isPresent());
            verify(studentRepository).findByIdOptional(99L);
        }
    }

    // =================================================================
    //  createStudent()
    // =================================================================
    @Nested
    @DisplayName("createStudent()")
    class CreateStudent {

        @Test
        @DisplayName("given valid and unique email, when createStudent, then persists and returns student")
        void givenValidAndUniqueEmail_whenCreateStudent_thenPersistsAndReturns() {
            // Given
            Student newStudent = new Student("Charlie", "charlie@test.com", 7);
            when(studentRepository.findByEmail("charlie@test.com")).thenReturn(Optional.empty());
            doNothing().when(studentRepository).persist(any(Student.class));

            // When
            Student persistedStudent = studentService.createStudent(newStudent);

            // Then
            assertNotNull(persistedStudent);
            assertEquals("Charlie", persistedStudent.getName());
            verify(notificationService).sendWelcomeEmail("charlie@test.com", "Charlie");
            verify(studentRepository).findByEmail("charlie@test.com");
            verify(studentRepository).persist(newStudent);
        }

        @Test
        @DisplayName("given duplicate email, when createStudent, then throws IllegalArgumentException")
        void givenDuplicateEmail_whenCreateStudent_thenThrowsException() {
            // Given
            Student existing = new Student(1L, "Dave", "dave@test.com", 8);
            when(studentRepository.findByEmail("dave@test.com")).thenReturn(Optional.of(existing));

            Student studentWithDuplicateEmail = new Student("Dave Jr", "dave@test.com", 7);

            // When / Then
            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> studentService.createStudent(studentWithDuplicateEmail)
            );
            assertTrue(ex.getMessage().contains("already exists"));
            verify(studentRepository, never()).persist(any(Student.class));
            verify(notificationService, never()).sendWelcomeEmail(anyString(), anyString());
        }
    }

    // =================================================================
    //  updateStudent()
    // =================================================================
    @Nested
    @DisplayName("updateStudent()")
    class UpdateStudent {

        @Test
        @DisplayName("given student exists, when updateStudent, then updates and returns student")
        void givenStudentExists_whenUpdateStudent_thenUpdatesFields() {
            // Given
            Student existing = new Student(1L, "Eve", "eve@test.com", 6);
            when(studentRepository.findByIdOptional(1L)).thenReturn(Optional.of(existing));
            Student updates = new Student("Eve Updated", "eve.new@test.com", 9);

            // When
            Optional<Student> result = studentService.updateStudent(1L, updates);

            // Then
            assertTrue(result.isPresent());
            assertEquals("Eve Updated", result.get().getName());
            assertEquals("eve.new@test.com", result.get().getEmail());
            assertEquals(9, result.get().getGrade());
        }

        @Test
        @DisplayName("given student does not exist, when updateStudent, then returns empty")
        void givenStudentDoesNotExist_whenUpdateStudent_thenReturnsEmpty() {
            // Given
            when(studentRepository.findByIdOptional(99L)).thenReturn(Optional.empty());

            // When
            Optional<Student> result = studentService.updateStudent(99L,
                    new Student("X", "x@test.com", 5));

            // Then
            assertFalse(result.isPresent());
        }
    }

    // =================================================================
    //  deleteStudent()
    // =================================================================
    @Nested
    @DisplayName("deleteStudent()")
    class DeleteStudent {

        @Test
        @DisplayName("given student exists, when deleteStudent, then returns true")
        void givenStudentExists_whenDeleteStudent_thenReturnsTrue() {
            // Given
            when(studentRepository.deleteById(1L)).thenReturn(true);

            // When
            boolean result = studentService.deleteStudent(1L);

            // Then
            assertTrue(result);
            verify(studentRepository).deleteById(1L);
        }

        @Test
        @DisplayName("given student does not exist, when deleteStudent, then returns false")
        void givenStudentDoesNotExist_whenDeleteStudent_thenReturnsFalse() {
            // Given
            when(studentRepository.deleteById(99L)).thenReturn(false);

            // When
            boolean result = studentService.deleteStudent(99L);

            // Then
            assertFalse(result);
            verify(studentRepository).deleteById(99L);
        }
    }

    @Nested
    @DisplayName("deleteStudent()")
    class Tests_With_Argument_Captor {
        /**
         * ArgumentCaptor captures the exact argument values that were passed
         * to a mock method call, so you can run assertions on them afterward.
         * <p>
         * WHEN TO USE IT:
         * Use ArgumentCaptor when the argument passed to a dependency is
         * computed or transformed inside the method under test, and you want
         * to verify that computation without changing the production API.
         * <p>
         * USE CASE:
         * After createStudent() persists the student it calls
         * notificationService.sendWelcomeEmail(email, name).
         * We want to verify that the two String arguments sent to the
         * notification service match the student we originally passed in.
         * Simple verify() would work for constants, but ArgumentCaptor lets
         * us inspect dynamically-built values and run flexible assertions.
         */
        @Test
        @DisplayName("given valid student, when createStudent, then captures correct email and name sent to notification service")
        void givenValidStudent_whenCreateStudent_thenCapturesCorrectNotificationArguments() {
            // Given
            Student student = new Student("Alice", "alice@school.com", 9);
            when(studentRepository.findByEmail("alice@school.com")).thenReturn(Optional.empty());
            doNothing().when(studentRepository).persist(any(Student.class));

            ArgumentCaptor<String> emailCaptor = ArgumentCaptor.forClass(String.class);
            ArgumentCaptor<String> nameCaptor = ArgumentCaptor.forClass(String.class);

            // When
            studentService.createStudent(student);

            // Then - capture the two arguments that were passed to sendWelcomeEmail
            verify(notificationService).sendWelcomeEmail(emailCaptor.capture(), nameCaptor.capture());

            assertEquals("alice@school.com", emailCaptor.getValue());
            assertEquals("Alice", nameCaptor.getValue());
        }

        // ==================================================================
        // Example 2: Spy on a real object
        // ==================================================================

        /**
         * A Spy wraps a REAL object. All method calls go to the genuine
         * implementation by default. You can selectively stub individual
         * methods to return controlled values while the rest runs for real.
         * <p>
         * WHEN TO USE IT:
         * Use Spy when a class has a method that delegates to another method
         * on the SAME object (self-delegation), and you want to isolate the
         * inner method while still running the outer method for real.
         * <p>
         * USE CASE:
         * GradeClassifierService.classifyAll() calls classify() for every student.
         * We stub classify(5) to return "STUBBED" while classifyAll() runs for real.
         * The student with grade 9 still gets the real result ("EXCELLENT"),
         * proving the stub only affects the targeted input.
         * <p>
         * IMPORTANT: always use doReturn().when(spy).method() with Spy,
         * NOT when(spy.method()).thenReturn(). The when() form calls the real
         * method during setup which can cause unexpected side effects.
         */
        @Test
        @DisplayName("given spy with stubbed classify(5), when classifyAll, then outer method uses stub for grade 5 and real logic for grade 9")
        void givenSpyWithStubbedClassify_whenClassifyAll_thenOuterMethodUsesStubForGrade5() {
            // Given
            GradeClassifierService classifierSpy = spy(new GradeClassifierService());
            List<Student> students = List.of(
                    new Student("Alice", "alice@test.com", 5),
                    new Student("Bob", "bob@test.com", 9)
            );

            doReturn(FAIL).when(classifierSpy).classify(5);

            // When
            List<GradeLabel> results = classifierSpy.classifyAll(students);

            // Then
            assertEquals(FAIL, results.get(0));
            assertEquals(EXCELLENT, results.get(1));
            verify(classifierSpy).classify(5);
            verify(classifierSpy).classify(9);
        }

        // ==================================================================
        // Example 3: Mocking a static method
        // ==================================================================

        /**
         * Mockito 5 (inline mock maker, enabled by default) can intercept
         * static method calls using MockedStatic. The static mock is scoped
         * to a try-with-resources block so the original static behaviour is
         * automatically restored when the block exits.
         * <p>
         * WHEN TO USE IT:
         * Static methods are hard to test because they bypass dependency
         * injection. Mock them when a static call produces non-deterministic
         * output (timestamps, random values, system calls) that would make
         * assertions unreliable.
         * <p>
         * USE CASE:
         * StudentIdGenerator.generate() builds a code from UUID.randomUUID(),
         * making the output different on every run. By mocking UUID.randomUUID()
         * to return a fixed UUID we can assert an exact expected code.
         * <p>
         * IMPORTANT: create any UUID instances you need (e.g. via UUID.fromString)
         * BEFORE opening the MockedStatic block. Inside the block ALL static
         * methods on UUID are intercepted - unstubbed ones return null, so
         * UUID.fromString() would return null if called inside the block.
         */
        @Test
        @DisplayName("given mocked UUID, when StudentIdGenerator.generate, then returns deterministic reference code")
        void givenMockedUUID_whenGenerate_thenReturnsDeterministicReferenceCode() {
            // Given - create UUID before opening the static mock scope
            UUID fixedUuid = UUID.fromString("abcdef12-0000-0000-0000-000000000000");

            try (MockedStatic<UUID> mockedUUID = mockStatic(UUID.class)) {
                mockedUUID.when(UUID::randomUUID).thenReturn(fixedUuid);

                // When
                String code = StudentIdGenerator.generate();

                // Then
                assertEquals("STU-ABCDEF12", code);
            }
        }

        // ==================================================================
        // Example 4: verify() pitfall - anyString() vs exact value
        // ==================================================================

        /**
         * PITFALL: verify() with argument matchers like anyString() is too permissive.
         * It accepts ANY string in that position, so it will PASS even if the method
         * was called with completely wrong or swapped arguments.
         * <p>
         * This test simulates a real bug: the two arguments to sendWelcomeEmail()
         * are swapped (name passed as email, email passed as name).
         * <p>
         * LESSON:
         * - anyString() verify -> PASSES despite the bug (gives false confidence)
         * - Exact-value verify -> would FAIL and expose the bug
         * <p>
         * Rule of thumb: use exact expected values in verify() unless you have
         * a good reason to accept any value. If you cannot predict the exact value,
         * use ArgumentCaptor to capture it and assert on it explicitly.
         */
        @Test
        @DisplayName("pitfall: verify with anyString passes even when arguments are swapped - exact value verify would fail")
        void pitfall_verifyWithAnyString_doesNotDetectSwappedArguments() {
            // Given - simulate a BUG: arguments are passed in the WRONG ORDER
            notificationService.sendWelcomeEmail(
                    "Alice",
                    "alice@school.com"
            );

            // When / Then
            verify(notificationService).sendWelcomeEmail(anyString(), anyString());
        }
    }
}
