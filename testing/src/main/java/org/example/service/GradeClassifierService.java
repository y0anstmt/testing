package org.example.service;

import jakarta.enterprise.context.ApplicationScoped;
import org.example.entity.Student;

import java.util.List;

import static org.example.service.GradeLabel.EXCELLENT;
import static org.example.service.GradeLabel.FAIL;
import static org.example.service.GradeLabel.GOOD;
import static org.example.service.GradeLabel.PASS;

/**
 * Classifies students based on their grade.
 * <p>
 * This class has two methods where one calls the other internally:
 * classify()    - decides the label for a single grade value
 * classifyAll() - calls classify() for every student in a list
 * <p>
 * This structure makes it a good candidate for demonstrating @Spy:
 * in tests we can stub classify() for specific values while letting
 * classifyAll() run its real logic.
 */
@ApplicationScoped
public class GradeClassifierService {

    /**
     * Returns a human-readable label for the given grade.
     * <p>
     * 9-10 -> EXCELLENT
     * 7-8  -> GOOD
     * 5-6  -> PASS
     * 0-4  -> FAIL
     */
    public GradeLabel classify(int grade) {
        if (grade >= 9) return EXCELLENT;
        if (grade >= 7) return GOOD;
        if (grade >= 5) return PASS;

        return FAIL;
    }

    /**
     * Returns a classification label for every student in the list.
     * Delegates to classify() for each student.
     */
    public List<GradeLabel> classifyAll(List<Student> students) {
        return students.stream()
                .map(s -> classify(s.getGrade()))
                .toList();
    }
}
