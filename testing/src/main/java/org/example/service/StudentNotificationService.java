package org.example.service;

import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

/**
 * Sends notifications to students.
 * Swap the body of {@link #sendWelcomeEmail} for a real mailer
 * (e.g. Quarkus Mailer) whenever needed — all injection points stay the same.
 */
@ApplicationScoped
public class StudentNotificationService {

    private static final Logger LOG = Logger.getLogger(StudentNotificationService.class);

    /**
     * Sends a welcome e-mail after a student is successfully enrolled.
     *
     * @param recipientEmail the student's e-mail address
     * @param studentName    the student's display name
     */
    public void sendWelcomeEmail(String recipientEmail, String studentName) {
        LOG.infof("Welcome e-mail sent to %s <%s>", studentName, recipientEmail);
    }
}
