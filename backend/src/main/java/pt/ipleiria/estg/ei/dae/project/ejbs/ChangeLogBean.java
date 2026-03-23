package pt.ipleiria.estg.ei.dae.project.ejbs;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import pt.ipleiria.estg.ei.dae.project.entities.ChangeLog;
import pt.ipleiria.estg.ei.dae.project.entities.Publication;
import pt.ipleiria.estg.ei.dae.project.entities.User;

import java.util.List;
import java.util.logging.Logger;

@Stateless
public class ChangeLogBean {

    private static final Logger logger = Logger.getLogger(ChangeLogBean.class.getName());

    @PersistenceContext
    private EntityManager em;

    @Transactional
    public ChangeLog create(Publication publication, User user, String fieldsJson, String description, String action) {
        if (publication == null || publication.getId() == null) {
            throw new IllegalArgumentException("Publication is required.");
        }
        if (user == null || user.getId() == null) {
            throw new IllegalArgumentException("User is required.");
        }
        if (action == null || action.isBlank()) {
            throw new IllegalArgumentException("Action is required.");
        }

        String safeFieldsJson = (fieldsJson == null || fieldsJson.isBlank()) ? "[]" : fieldsJson;

        ChangeLog log = new ChangeLog(publication, user, safeFieldsJson, description, action);
        em.persist(log);

        logger.info("ChangeLog registered -> Publication ID: " + publication.getId()
                + " | User: " + user.getUsername()
                + " | Action: " + action);

        return log;
    }

    public List<ChangeLog> findByPublication(Long publicationId) {
        logger.info("Fetching ChangeLogs for publication ID " + publicationId);
        return em.createNamedQuery("ChangeLog.findByPublication", ChangeLog.class)
                .setParameter("publicationId", publicationId)
                .getResultList();
    }

    public List<ChangeLog> findByUser(String username) {
        logger.info("Fetching ChangeLogs for user " + username);
        return em.createNamedQuery("ChangeLog.findByUser", ChangeLog.class)
                .setParameter("username", username)
                .getResultList();
    }
}

