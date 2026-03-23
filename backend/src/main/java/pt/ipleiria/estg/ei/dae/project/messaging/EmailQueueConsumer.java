package pt.ipleiria.estg.ei.dae.project.messaging;

import jakarta.ejb.ActivationConfigProperty;
import jakarta.ejb.MessageDriven;
import jakarta.ejb.EJB;
import jakarta.jms.Message;
import jakarta.jms.MessageListener;
import jakarta.jms.ObjectMessage;
import jakarta.jms.JMSException;

import pt.ipleiria.estg.ei.dae.project.ejbs.EmailSenderBean;

import java.util.logging.Logger;

@MessageDriven(
        activationConfig = {
                @ActivationConfigProperty(propertyName = "destinationLookup", propertyValue = "java:/jms/queue/EmailQueue"),
                @ActivationConfigProperty(propertyName = "destinationType", propertyValue = "jakarta.jms.Queue")
        }
)
public class EmailQueueConsumer implements MessageListener {

    private static final Logger logger = Logger.getLogger(EmailQueueConsumer.class.getName());

    @EJB
    private EmailSenderBean emailSender;

    @Override
    public void onMessage(Message message) {
        if (!(message instanceof ObjectMessage objectMessage)) {
            logger.warning("Unsupported message type received in EmailQueueConsumer.");
            return;
        }

        try {
            Object payload = objectMessage.getObject();
            if (!(payload instanceof EmailMessage emailMessage)) {
                logger.warning("Unsupported payload received in EmailQueueConsumer.");
                return;
            }

            emailSender.sendPlainText(emailMessage.getTo(), emailMessage.getSubject(), emailMessage.getBody());
        } catch (JMSException e) {
            logger.warning("Failed to process email queue message: " + e.getMessage());
            throw new IllegalStateException("Failed to process email queue message.", e);
        }
    }
}
