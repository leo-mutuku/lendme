// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.notification;

/**
 * Delivers one plain-text email.
 *
 * Two implementations, chosen by configuration (polymorphism instead of an if):
 * SmtpEmailSender when MAIL_HOST is set, LogEmailSender otherwise.
 * The open/closed principle lets another channel implement this contract without changing email templates.
 */
public interface EmailSender {

    void send(String to, String subject, String body);

    /** How emails are delivered, for the admin settings page. Each implementation describes itself. */
    String channel();
}
