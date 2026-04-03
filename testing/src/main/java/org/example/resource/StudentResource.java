package org.example.resource;

import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.example.entity.Student;
import org.example.service.StudentService;

/**
 * RESOURCE (Controller) LAYER — handles HTTP requests and produces HTTP responses.
 * <p>
 * This class does NOT contain business logic; it simply:
 * 1. Receives an HTTP request.
 * 2. Delegates to the Service layer.
 * 3. Converts the result into an appropriate HTTP response.
 * <p>
 * Base path: /students
 * Swagger UI (dev mode): http://localhost:8080/q/swagger-ui
 */
@Path("/students")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class StudentResource {

    @Inject
    StudentService studentService;

    // -------------------------------------------------------
    // GET /students  →  retrieve all students
    // -------------------------------------------------------
    @GET
    public Response getAllStudents() {
        return Response.ok(studentService.getAllStudents()).build();
    }

    // -------------------------------------------------------
    // GET /students/{id}  →  retrieve one student by ID
    // -------------------------------------------------------
    @GET
    @Path("/{id}")
    public Response getStudentById(@PathParam("id") Long id) {
        return studentService.getStudentById(id)
                .map(s -> Response.ok(s).build())
                .orElse(Response.status(Response.Status.NOT_FOUND)
                        .entity("No student found with id: " + id)
                        .build());
    }

    // -------------------------------------------------------
    // POST /students  →  create a new student
    // @Valid triggers Bean Validation on the request body
    // -------------------------------------------------------
    @POST
    public Response createStudent(@Valid Student student) {
        try {
            return Response
                    .status(Response.Status.CREATED)
                    .entity(studentService.createStudent(student))
                    .build();
        } catch (IllegalArgumentException e) {
            // Business rule violation: duplicate email
            return Response.status(Response.Status.CONFLICT)
                    .entity(e.getMessage())
                    .build();
        }
    }

    // -------------------------------------------------------
    // PUT /students/{id}  →  update an existing student
    // -------------------------------------------------------
    @PUT
    @Path("/{id}")
    public Response updateStudent(@PathParam("id") Long id, @Valid Student student) {
        return studentService.updateStudent(id, student)
                .map(updatedStudent -> Response.ok(updatedStudent).build())
                .orElse(Response.status(Response.Status.NOT_FOUND)
                        .entity("No student found with id: " + id)
                        .build());
    }

    // -------------------------------------------------------
    // DELETE /students/{id}  →  delete a student
    // -------------------------------------------------------
    @DELETE
    @Path("/{id}")
    public Response deleteStudent(@PathParam("id") Long id) {
        boolean deleted = studentService.deleteStudent(id);
        if (deleted) {
            return Response.noContent().build();           // 204 No Content
        }

        return Response.status(Response.Status.NOT_FOUND)
                .entity("No student found with id: " + id)
                .build();
    }

}

