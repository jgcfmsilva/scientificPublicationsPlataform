package pt.ipleiria.estg.ei.dae.project.messaging;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.jms.JMSContext;
import jakarta.jms.Queue;
import jakarta.annotation.Resource;

import java.util.logging.Logger;

@Stateless
public class EmailQueueProducer {

    private static final Logger logger = Logger.getLogger(EmailQueueProducer.class.getName());

    @Resource(lookup = "java:/jms/queue/EmailQueue")
    private Queue emailQueue;

    @Inject
    private JMSContext jmsContext;

    public void enqueue(EmailMessage message) {
        if (message == null) {
            logger.warning("Attempted to enqueue a null email message.");
            return;
        }

        jmsContext.createProducer().send(emailQueue, message);
        logger.fine("Email message enqueued for: " + message.getTo());
    }
}
