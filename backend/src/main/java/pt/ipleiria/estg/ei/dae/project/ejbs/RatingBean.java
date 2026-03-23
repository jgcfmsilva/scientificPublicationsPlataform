package pt.ipleiria.estg.ei.dae.project.ejbs;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

import pt.ipleiria.estg.ei.dae.project.entities.Publication;
import pt.ipleiria.estg.ei.dae.project.entities.Rating;
import pt.ipleiria.estg.ei.dae.project.entities.User;

import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

@Stateless
public class RatingBean {

    private static final Logger logger = Logger.getLogger(RatingBean.class.getName());

    @PersistenceContext
    private EntityManager em;

    public Rating find(Long id) {
        return em.find(Rating.class, id);
    }

    @Transactional
    public Rating create(User user, Publication publication, int value) {
        if (user == null || publication == null) {
            throw new IllegalArgumentException("User and publication are required.");
        }
        if (value < 1 || value > 5) {
            throw new IllegalArgumentException("Rating value must be between 1 and 5.");
        }

        Rating rating = new Rating(user, publication, value);
        em.persist(rating);

        logger.info("Rating created by " + user.getUsername() + " for publication " + publication.getId() + " -> " + value);
        return rating;
    }

    public Optional<Rating> findByUserAndPublication(User user, Publication publication) {
        if (user == null || publication == null) return Optional.empty();

        List<Rating> ratings = em.createQuery(
                        "SELECT r FROM Rating r " +
                                "JOIN FETCH r.user " +
                                "JOIN FETCH r.publication " +
                                "WHERE r.user.id = :userId AND r.publication.id = :pubId",
                        Rating.class)
                .setParameter("userId", user.getId())
                .setParameter("pubId", publication.getId())
                .getResultList();

        return ratings.isEmpty() ? Optional.empty() : Optional.of(ratings.get(0));
    }

    @Transactional
    public Rating updateValue(Rating rating, int newValue) {
        if (rating == null) {
            throw new IllegalArgumentException("Rating is required.");
        }
        if (newValue < 1 || newValue > 5) {
            throw new IllegalArgumentException("Rating value must be between 1 and 5.");
        }

        rating.setValue(newValue);
        Rating merged = em.merge(rating);

        logger.info("Rating updated (id=" + merged.getId() + ") -> " + newValue);
        return merged;
    }

    @Transactional
    public void remove(Rating rating) {
        if (rating == null) {
            throw new IllegalArgumentException("Rating is required.");
        }

        Rating managed = em.contains(rating) ? rating : em.merge(rating);
        Publication publication = managed.getPublication();
        if (publication != null) {
            publication.getRatings().remove(managed);
        }
        em.remove(managed);

        logger.info("Rating removed (id=" + managed.getId() + ")");
    }

    public double averageByPublication(Long publicationId) {
        if (publicationId == null) return 0.0;

        Double avg = em.createNamedQuery("Rating.getAverageByPublication", Double.class)
                .setParameter("pubId", publicationId)
                .getSingleResult();

        return avg != null ? avg : 0.0;
    }

    public List<Rating> getAllByPublication(Long publicationId) {
        return em.createQuery("SELECT r FROM Rating r WHERE r.publication.id = :id", Rating.class)
                .setParameter("id", publicationId)
                .getResultList();
    }
}
