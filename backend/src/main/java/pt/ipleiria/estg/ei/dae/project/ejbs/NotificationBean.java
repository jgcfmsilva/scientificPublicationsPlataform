package pt.ipleiria.estg.ei.dae.project.ejbs;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import pt.ipleiria.estg.ei.dae.project.entities.Publication;
import pt.ipleiria.estg.ei.dae.project.entities.Tag;
import pt.ipleiria.estg.ei.dae.project.entities.User;
import pt.ipleiria.estg.ei.dae.project.enums.RoleEnum;
import pt.ipleiria.estg.ei.dae.project.messaging.EmailMessage;
import pt.ipleiria.estg.ei.dae.project.messaging.EmailQueueProducer;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

@Stateless
public class NotificationBean {

    private static final Logger logger = Logger.getLogger(NotificationBean.class.getName());

    @PersistenceContext
    private EntityManager em;

    @EJB
    private TagBean tagBean;

    @EJB
    private EmailQueueProducer emailQueueProducer;

    public void sendNotification(Tag tag, String subject, String message) {
        if (tag == null || subject == null || subject.isBlank() || message == null || message.isBlank()) {
            logger.warning("Attempted to send a notification with invalid parameters.");
            throw new IllegalArgumentException("Invalid notification parameters.");
        }

        Tag managedTag = em.find(Tag.class, tag.getId());
        if (managedTag == null) {
            logger.warning("Attempted to send a notification to a non-existing tag (ID: " + tag.getId() + ").");
            throw new IllegalArgumentException("Tag not found.");
        }

        if (managedTag.getSubscribers() == null || managedTag.getSubscribers().isEmpty()) {
            logger.info("No subscribers found for tag '" + managedTag.getName() + "'. Notification skipped.");
            return;
        }

        for (User user : managedTag.getSubscribers()) {
            try {
                if (user.getEmail() != null && !user.getEmail().isBlank()) {
                    sendEmail(user.getEmail(), subject, message);
                    logger.info("Notification sent to " + user.getEmail() + " | Subject: " + subject);
                } else {
                    logger.warning("User " + user.getUsername() + " has no email address defined.");
                }
            } catch (Exception e) {
                logger.warning("Failed to notify user '" + user.getUsername() + "': " + e.getMessage());
            }
        }
    }

    public void notifyTagSubscribers(Publication publication) {
        if (publication == null || publication.getTags() == null) {
            logger.warning("Attempted to notify tag subscribers with an invalid publication.");
            return;
        }

        logger.info("Notifying tag subscribers for publication: " + publication.getTitle());
        Set<User> notified = new HashSet<>();

        for (Tag tag : publication.getTags()) {
            Tag managedTag = em.find(Tag.class, tag.getId());
            if (managedTag == null) {
                logger.warning("Non-existing tag ignored: " + tag.getName());
                continue;
            }

            List<User> subscribers = tagBean.getSubscribers(managedTag);
            if (subscribers.isEmpty()) {
                logger.fine("No subscribers for tag: " + managedTag.getName());
                continue;
            }

            for (User user : subscribers) {
                if (notified.add(user)) {
                    sendEmail(
                            user.getEmail(),
                            "New activity in tag " + managedTag.getName(),
                            "A publication associated with the tag '" + managedTag.getName() +
                                    "' has been updated: " + publication.getTitle()
                    );
                    logger.fine("Notification sent to '" + user.getUsername() +
                            "' regarding tag '" + managedTag.getName() + "'.");
                }
            }
        }

        logger.info("Notification process completed for publication: " + publication.getTitle());
    }

    public void notifyAdmins(String message) {
        if (message == null || message.isBlank()) {
            logger.warning("Attempted to notify administrators with an empty message.");
            return;
        }

        logger.info("Notifying administrators...");
        List<User> admins = em.createQuery(
                        "SELECT u FROM User u WHERE u.role = :role AND u.active = true", User.class)
                .setParameter("role", RoleEnum.ADMIN.getValue())
                .getResultList();

        if (admins.isEmpty()) {
            logger.warning("No active administrators found for notification.");
            return;
        }

        for (User admin : admins) {
            sendEmail(
                    admin.getEmail(),
                    "[Admin Alert] New activity on the platform",
                    message
            );
            logger.fine("Administrative alert sent to: " + admin.getEmail());
        }

        logger.info("All administrators have been successfully notified.");
    }

    private void sendEmail(String to, String subject, String content) {
        if (to == null || to.isBlank()) {
            logger.warning("Invalid email address. Notification skipped.");
            return;
        }

        emailQueueProducer.enqueue(new EmailMessage(to, subject, content));
        logger.fine("Email queued → " + to + " | " + subject);
    }
}
