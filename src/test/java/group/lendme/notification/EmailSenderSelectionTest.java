// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.notification;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** Spring injects exactly one EmailSender, chosen by whether MAIL_HOST (spring.mail.host) is set. */
class EmailSenderSelectionTest {

    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withUserConfiguration(SmtpEmailSender.class, LogEmailSender.class)
            .withBean(JavaMailSender.class, () -> mock(JavaMailSender.class))
            .withPropertyValues("lendme.mail.from=no-reply@lendme.local");

    @Test
    void usesSmtpWhenMailHostIsSet() {
        context.withPropertyValues("spring.mail.host=smtp.gmail.com")
                .run(ctx -> assertThat(ctx).getBean(EmailSender.class).isInstanceOf(SmtpEmailSender.class));
    }

    @Test
    void writesToTheLogWhenMailHostIsEmpty() {
        context.run(ctx -> assertThat(ctx).getBean(EmailSender.class).isInstanceOf(LogEmailSender.class));
    }
}
