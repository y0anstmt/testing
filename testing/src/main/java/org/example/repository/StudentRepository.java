package org.example.repository;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import org.example.entity.Student;

import java.util.List;
import java.util.Optional;

/**
 * REPOSITORY LAYER — responsible for all database operations.
 * <p>
 * Panache Repository pattern:
 * - The entity ({@link Student}) is a plain JPA class.
 * - This class implements PanacheRepository<Student>, which provides
 * ready-made CRUD methods: listAll(), findById(), persist(), deleteById(), etc.
 * - Custom queries are added as regular methods.
 *
 * @see io.quarkus.hibernate.orm.panache.PanacheRepository
 */
@ApplicationScoped
public class StudentRepository implements PanacheRepository<Student> {

    /**
     * Find a student by their email address.
     * Panache HQL shorthand: "email" maps to the entity field name.
     */
    public Optional<Student> findByEmail(String email) {
        return find("email", email).firstResultOptional();
    }

    /**
     * Find all students with a given grade.
     */
    public List<Student> findByGrade(Integer grade) {
        return list("grade", grade);
    }

    /**
     * Case-insensitive name search using a JPQL expression.
     */
    public List<Student> findByNameContaining(String namePart) {
        return list("LOWER(name) LIKE LOWER(?1)", "%" + namePart + "%");
    }
}

