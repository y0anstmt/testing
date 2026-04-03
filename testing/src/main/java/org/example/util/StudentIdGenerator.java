package org.example.util;

import java.util.UUID;

/**
 * Generates unique reference codes for students.
 *
 * The code is derived from a random UUID, which makes it
 * non-deterministic at runtime. That non-determinism is exactly
 * what we need to control in tests — by mocking UUID.randomUUID()
 * we can assert on a predictable output.
 *
 * Example output: "STU-A1B2C3D4"
 */
public class StudentIdGenerator {

    private StudentIdGenerator() {
        // utility class — no instances needed
    }

    /**
     * Generates an 8-character reference code prefixed with "STU-".
     * Uses UUID.randomUUID() internally, which can be mocked in tests.
     */
    public static String generate() {
        return "STU-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 8)
                .toUpperCase();
    }
}

