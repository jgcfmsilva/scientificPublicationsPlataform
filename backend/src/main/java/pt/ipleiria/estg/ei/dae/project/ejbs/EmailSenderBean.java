package pt.ipleiria.estg.ei.dae.project.ejbs;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Stateless;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.logging.Logger;

@Stateless
public class EmailSenderBean {

    private static final Logger logger = Logger.getLogger(EmailSenderBean.class.getName());

    private Session session;
    private String fromAddress;

    @PostConstruct
    public void init() {
        String host = getEnv("SMTP_HOST", "mailpit");
        String port = getEnv("SMTP_PORT", "1025");
        String username = getEnv("SMTP_USERNAME", "");
        String password = getEnv("SMTP_PASSWORD", "");
        String startTls = getEnv("SMTP_STARTTLS", "false");
        this.fromAddress = getEnv("SMTP_FROM", "no-reply@dae.local");

        Properties props = new Properties();
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", port);
        props.put("mail.smtp.auth", String.valueOf(!username.isBlank()));
        props.put("mail.smtp.starttls.enable", startTls);
        props.put("mail.smtp.connectiontimeout", "5000");
        props.put("mail.smtp.timeout", "5000");

        if (!username.isBlank()) {
            this.session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(username, password);
                }
            });
        } else {
            this.session = Session.getInstance(props);
        }
    }

    public void sendPlainText(String to, String subject, String body) {
        if (to == null || to.isBlank()) {
            logger.warning("Invalid email address. Email not sent.");
            return;
        }

        try {
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(fromAddress));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to, false));
            message.setSubject(subject == null ? "" : subject, StandardCharsets.UTF_8.name());
            message.setText(body == null ? "" : body, StandardCharsets.UTF_8.name());

            Transport.send(message);
            logger.fine("Email sent to " + to);
        } catch (Exception e) {
            logger.warning("Failed to send email to " + to + ": " + e.getMessage());
            throw new IllegalStateException("Email sending failed.", e);
        }
    }

    private String getEnv(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
