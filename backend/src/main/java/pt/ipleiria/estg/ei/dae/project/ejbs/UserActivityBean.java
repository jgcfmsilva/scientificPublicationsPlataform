package pt.ipleiria.estg.ei.dae.project.ejbs;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import pt.ipleiria.estg.ei.dae.project.entities.User;
import pt.ipleiria.estg.ei.dae.project.entities.UserActivity;

@Stateless
public class UserActivityBean {

    private static final Logger logger = Logger.getLogger(UserActivityBean.class.getName());

    @PersistenceContext
    private EntityManager em;

    @Transactional
    public UserActivity create(User user, String description, LocalDateTime actionDate) {
        if (user == null) {
            throw new IllegalArgumentException("User is required");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Description is required");
        }
        if (actionDate == null) {
            throw new IllegalArgumentException("Action date is required");
        }

        UserActivity activity = new UserActivity(user, description, actionDate);
        em.persist(activity);
        logger.info("UserActivity registered -> User ID: " + user.getId());
        return activity;
    }

    public List<UserActivity> listByUser(User user, LocalDateTime from, LocalDateTime to, int limit, int offset) {
        if (user == null) {
            return new ArrayList<>();
        }

        StringBuilder jpql = new StringBuilder("SELECT ua FROM UserActivity ua WHERE ua.user = :user");
        if (from != null) {
            jpql.append(" AND ua.actionDate >= :from");
        }
        if (to != null) {
            jpql.append(" AND ua.actionDate <= :to");
        }
        jpql.append(" ORDER BY ua.actionDate DESC");

        var query = em.createQuery(jpql.toString(), UserActivity.class)
                .setParameter("user", user);
        if (from != null) {
            query.setParameter("from", from);
        }
        if (to != null) {
            query.setParameter("to", to);
        }
        if (offset > 0) {
            query.setFirstResult(offset);
        }
        if (limit > 0) {
            query.setMaxResults(limit);
        }
        return query.getResultList();
    }

    public List<UserActivity> listAll(LocalDateTime from, LocalDateTime to, int limit, int offset, String excludeUsername) {
        StringBuilder jpql = new StringBuilder("SELECT ua FROM UserActivity ua WHERE ua.user IS NOT NULL");
        if (excludeUsername != null && !excludeUsername.isBlank()) {
            jpql.append(" AND LOWER(ua.user.username) <> :excludeUsername");
        }
        if (from != null) {
            jpql.append(" AND ua.actionDate >= :from");
        }
        if (to != null) {
            jpql.append(" AND ua.actionDate <= :to");
        }
        jpql.append(" ORDER BY ua.actionDate DESC");

        var query = em.createQuery(jpql.toString(), UserActivity.class);
        if (excludeUsername != null && !excludeUsername.isBlank()) {
            query.setParameter("excludeUsername", excludeUsername.toLowerCase());
        }
        if (from != null) {
            query.setParameter("from", from);
        }
        if (to != null) {
            query.setParameter("to", to);
        }
        if (offset > 0) {
            query.setFirstResult(offset);
        }
        if (limit > 0) {
            query.setMaxResults(limit);
        }
        return query.getResultList();
    }

    public long countAll() {
        return em.createQuery("SELECT COUNT(ua) FROM UserActivity ua", Long.class)
                .getSingleResult();
    }
}
