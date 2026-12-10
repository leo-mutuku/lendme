package group.lendme.notification;

/**
 * Delivers one plain-text email.
 *
 * Two implementations, chosen by configuration (polymorphism instead of an if):
 * SmtpEmailSender when MAIL_HOST is set, LogEmailSender otherwise.
 */
public interface EmailSender {

    void send(String to, String subject, String body);
}
