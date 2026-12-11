// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

/**
 * Used when MAIL_HOST is not set: writes the email to the log instead of sending it,
 * so registration and login codes can be read locally without an SMTP server.
 */
@Slf4j
@Component
@ConditionalOnExpression("'${spring.mail.host:}' == ''")
public class LogEmailSender implements EmailSender {

    @Override
    public String channel() {
        return "Not sent: written to the server log (development)";
    }

    // Polymorphism lets the caller use the same send operation in development.
    @Override
    public void send(String to, String subject, String body) {
        log.warn("MAIL_HOST not set - email NOT sent. To: {} | Subject: {}\n{}", to, subject, body);
    }
}
