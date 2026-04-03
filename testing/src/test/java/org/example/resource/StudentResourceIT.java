package org.example.resource;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.example.entity.Student;
import org.example.infrastructure.PostgreSQLTestResource;
import org.example.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 *
 * INTEGRATION TEST
 *
 * What is an integration test?
 * -> Tests the WHOLE application stack together:
 * HTTP Request -> Resource -> Service -> Repository -> DB
 * -> Uses a REAL PostgreSQL database (via Testcontainers).
 * -> Slower than unit tests - Docker container must start.
 * -> No mocking - everything is real.
 * --------------------------------------------------------------
 * Key annotations:
 *
 * @QuarkusTest - starts the full Quarkus application
 * @WithTestResource - starts a PostgreSQL Docker container
 * before any test runs
 * REST Assured        - fluent API for HTTP assertions
 * ==============================================================
 */
@QuarkusTest
@WithTestResource(PostgreSQLTestResource.class)
class StudentResourceIT {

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
    //  POST /students
    // =================================================================

    @Test
    @DisplayName("given valid student, when saving student, then returns 201 with body")
    void givenValidStudent_whenSavingStudent_thenReturns201() {
        // Given
        String body = """
                {
                    "name":  "Alice Johnson",
                    "email": "alice@school.com",
                    "grade": 9
                }
                """;

        // When / Then - HTTP layer
        long id = given()
                .contentType(ContentType.JSON)
                .body(body)
                .when()
                .post("/students")
                .then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("name", equalTo("Alice Johnson"))
                .body("email", equalTo("alice@school.com"))
                .body("grade", equalTo(9))
                .extract().jsonPath().getLong("id");

        // Then - verify the row was actually written to the database
        Student savedStudent = studentRepository.findById(id);
        assertNotNull(savedStudent);
        assertEquals("Alice Johnson", savedStudent.getName());
        assertEquals("alice@school.com", savedStudent.getEmail());
        assertEquals(9, savedStudent.getGrade());
    }

    @Test
    @DisplayName("given duplicate email, when saving student, then returns 409 Conflict")
    void givenDuplicateEmail_whenSavingStudent_thenReturns409() {
        // Given
        String body = """
                {"name": "Alice", "email": "duplicate@test.com", "grade": 8}
                """;
        given().contentType(ContentType.JSON).body(body)
                .post("/students").then().statusCode(201);

        // When / Then - second call with same email must be rejected
        given().contentType(ContentType.JSON).body(body)
                .post("/students").then().statusCode(409);

        // Then - verify exactly one record was persisted (duplicate rejected at DB level)
        assertEquals(1, studentRepository.count());
        assertTrue(studentRepository.findByEmail("duplicate@test.com").isPresent());
    }

    @Test
    @DisplayName("given valid email format, when saving student, then returns 201")
    void givenValidEmailFormat_whenSavingStudent_thenReturns201() {
        // Given
        String body = """
                {
                "name": "Valid User",
                "email": "valid.user+tag@example.co.uk",
                "grade": 7
                }
                """;

        // When / Then - HTTP layer
        given()
                .contentType(ContentType.JSON)
                .body(body)
                .when()
                .post("/students")
                .then()
                .statusCode(201)
                .body("email", equalTo("valid.user+tag@example.co.uk"));

        // Then - verify the row was actually written to the database with correct fields
        Student savedStudent = studentRepository.findByEmail("valid.user+tag@example.co.uk").get();
        assertEquals("Valid User", savedStudent.getName());
        assertEquals(7, savedStudent.getGrade());
    }

    /**
     * PARAMETERISED INTEGRATION TEST - sends a real HTTP POST for each invalid email.
     * <p>
     * The full stack is exercised end-to-end:
     * HTTP -> StudentResource (@Valid) -> StudentService (Validator) -> Repository
     * <p>
     * Bean Validation on the resource layer (@Valid) catches the bad email before
     * the service is even called, returning 400 Bad Request automatically.
     * The parameterised approach documents exactly which formats the API rejects.
     */
    @ParameterizedTest(name = "[{index}] saving student with email=''{0}'' -> 400 Bad Request")
    @ValueSource(strings = {
            "plaintext",
            "user@",
            "@domain.com",
            "user@@domain.com",
            "user name@domain.com"
    })
    @DisplayName("given invalid email format, when saving student, then returns 400")
    void givenInvalidEmailFormat_whenSavingStudent_thenReturns400(String invalidEmail) {
        // Given
        String body = String.format(
                "{\"name\": \"Test\", \"email\": \"%s\", \"grade\": 8}", invalidEmail);

        // When / Then
        given()
                .contentType(ContentType.JSON)
                .body(body)
                .when()
                .post("/students")
                .then()
                .statusCode(400);
    }

    // =================================================================
    //  GET /students
    // =================================================================

    @Test
    @DisplayName("given students exist, when fetching all students, then returns list of all students")
    void givenStudentsExist_whenFetchingAllStudents_thenReturnsList() {
        // Given - insert directly into DB, bypassing the API (POST is not what's being tested here)
        saveStudentInDb("Bob Smith", "bob@school.com", 8);
        saveStudentInDb("Carol White", "carol@school.com", 10);

        // When / Then - HTTP layer
        given()
                .when()
                .get("/students")
                .then()
                .statusCode(200)
                .body("size()", equalTo(2))
                .body("name", hasItems("Bob Smith", "Carol White"));

        // Then - verify the DB actually holds exactly those two rows
        assertEquals(2, studentRepository.count());
        assertTrue(studentRepository.findByEmail("bob@school.com").isPresent());
        assertTrue(studentRepository.findByEmail("carol@school.com").isPresent());
    }

    @Test
    @DisplayName("given no students exist, when fetching all students, then returns empty array")
    void givenNoStudents_whenFetchingAllStudents_thenReturnsEmptyArray() {
        // Given - database is empty (cleaned in @BeforeEach)

        // When / Then
        given()
                .when()
                .get("/students")
                .then()
                .statusCode(200)
                .body("size()", equalTo(0));
    }

    // =================================================================
    //  GET /students/{id}
    // =================================================================

    @Test
    @DisplayName("given student exists, when fetching student by id, then returns the student")
    void givenStudentExists_whenFetchingStudentById_thenReturnsStudent() {
        // Given
        int id = given()
                .contentType(ContentType.JSON)
                .body("""
                        {"name": "Dave Brown", "email": "dave@school.com", "grade": 7}
                        """)
                .post("/students")
                .then().statusCode(201)
                .extract().path("id");

        // When / Then
        given()
                .when()
                .get("/students/" + id)
                .then()
                .statusCode(200)
                .body("name", equalTo("Dave Brown"))
                .body("email", equalTo("dave@school.com"))
                .body("grade", equalTo(7));
    }

    @Test
    @DisplayName("given student does not exist, when fetching student by id, then returns 404")
    void givenStudentDoesNotExist_whenFetchingStudentById_thenReturns404() {
        // Given - no student with id 9999

        // When / Then
        given()
                .when()
                .get("/students/9999")
                .then()
                .statusCode(404);
    }

    // =================================================================
    //  PUT /students/{id}
    // =================================================================

    @Test
    @DisplayName("given student exists, when updating student, then returns 200 with updated data")
    void givenStudentExists_whenUpdatingStudent_thenReturns200() {
        // Given
        long id = given()
                .contentType(ContentType.JSON)
                .body("""
                        {"name": "Eve Davis", "email": "eve@school.com", "grade": 6}
                        """)
                .post("/students")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");

        // When / Then - HTTP layer
        given()
                .contentType(ContentType.JSON)
                .body("""
                        {"name": "Eve Davis Updated", "email": "eve.updated@school.com", "grade": 8}
                        """)
                .when()
                .put("/students/" + id)
                .then()
                .statusCode(200)
                .body("name", equalTo("Eve Davis Updated"))
                .body("grade", equalTo(8));

        // Then - verify the DB row was actually modified, not just the response
        Student updated = studentRepository.findById(id);
        assertNotNull(updated);
        assertEquals("Eve Davis Updated", updated.getName());
        assertEquals("eve.updated@school.com", updated.getEmail());
        assertEquals(8, updated.getGrade());
    }

    @Test
    @DisplayName("given student does not exist, when updating student, then returns 404")
    void givenStudentDoesNotExist_whenUpdatingStudent_thenReturns404() {
        // Given - no student with id 9999

        // When / Then
        given()
                .contentType(ContentType.JSON)
                .body("""
                        {"name": "Ghost", "email": "ghost@school.com", "grade": 5}
                        """)
                .when()
                .put("/students/9999")
                .then()
                .statusCode(404);
    }

    // =================================================================
    //  DELETE /students/{id}
    // =================================================================

    @Test
    @DisplayName("given student exists, when deleting student, then returns 204 and student is gone")
    void givenStudentExists_whenDeletingStudent_thenReturns204() {
        // Given
        long id = given()
                .contentType(ContentType.JSON)
                .body("""
                        {"name": "Frank Miller", "email": "frank@school.com", "grade": 5}
                        """)
                .post("/students")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");

        // When
        given().when()
                .delete("/students/" + id)
                .then().statusCode(204);

        // Then - HTTP layer: student no longer reachable via API
        given().when()
                .get("/students/" + id)
                .then().statusCode(404);

        // Then - DB layer: verify the row was physically removed from the database
        assertTrue(studentRepository.findByIdOptional(id).isEmpty());
    }

    @Test
    @DisplayName("given student does not exist, when deleting student, then returns 404")
    void givenStudentDoesNotExist_whenDeletingStudent_thenReturns404() {
        // Given - no student with id 9999

        // When / Then
        given().when()
                .delete("/students/9999")
                .then().statusCode(404);
    }


    // =================================================================
    //  Helpers
    // =================================================================

    /**
     * Inserts a student directly into the database, bypassing the HTTP layer.
     * Use this in the Given step when the API under test is NOT the POST endpoint,
     * so the test does not depend on POST working correctly.
     */
    private void saveStudentInDb(String name, String email, int grade) {
        QuarkusTransaction.requiringNew().run(() ->
                studentRepository.persist(new Student(name, email, grade))
        );
    }
}
