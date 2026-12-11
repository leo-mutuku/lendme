// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.notification;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Sends real email through the SMTP server in spring.mail.* (MAIL_HOST etc.). */
@Component
@ConditionalOnExpression("'${spring.mail.host:}' != ''")
public class SmtpEmailSender implements EmailSender {

    // Encapsulation keeps SMTP configuration and the mail client inside this sender.
    private final JavaMailSender mailSender;
    private final String from;

    public SmtpEmailSender(JavaMailSender mailSender, @Value("${lendme.mail.from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public String channel() {
        return "Real email (SMTP)";
    }

    @Override
    public void send(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
    }
}
