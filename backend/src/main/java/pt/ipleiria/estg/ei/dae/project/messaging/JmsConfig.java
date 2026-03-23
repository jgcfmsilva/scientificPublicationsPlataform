package pt.ipleiria.estg.ei.dae.project.messaging;

import jakarta.jms.JMSDestinationDefinition;
import jakarta.jms.JMSDestinationDefinitions;

@JMSDestinationDefinitions({
        @JMSDestinationDefinition(
                name = "java:/jms/queue/EmailQueue",
                interfaceName = "jakarta.jms.Queue",
                destinationName = "EmailQueue"
        )
})
public class JmsConfig {
}
