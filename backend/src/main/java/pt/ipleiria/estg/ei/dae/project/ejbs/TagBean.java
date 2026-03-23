package pt.ipleiria.estg.ei.dae.project.ejbs;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.*;
import jakarta.transaction.Transactional;
import pt.ipleiria.estg.ei.dae.project.entities.Tag;
import pt.ipleiria.estg.ei.dae.project.entities.User;

import java.util.*;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@Stateless
public class TagBean {

    private static final Logger logger = Logger.getLogger(TagBean.class.getName());

    @PersistenceContext
    private EntityManager em;

    @EJB
    private PublicationBean publicationBean;

    public Tag find(Long id) {
        if (id == null)
            throw new IllegalArgumentException("Tag ID cannot be null.");

        List<Tag> tags = em.createQuery(
                        "SELECT DISTINCT t FROM Tag t LEFT JOIN FETCH t.subscribers WHERE t.id = :id AND t.deletedAt IS NULL",
                        Tag.class)
                .setParameter("id", id)
                .getResultList();

        if (tags.isEmpty())
            throw new EntityNotFoundException("Tag not found.");

        return tags.get(0);
    }

    public Tag findByName(String name) {
        if (name == null || name.isBlank())
            throw new IllegalArgumentException("Tag name cannot be empty.");

        List<Tag> list = em.createQuery(
                "SELECT DISTINCT t FROM Tag t LEFT JOIN FETCH t.subscribers " +
                "WHERE LOWER(t.name) = LOWER(:name) AND t.deletedAt IS NULL", Tag.class)
            .setParameter("name", name.trim())
            .getResultList();

        return list.isEmpty() ? null : list.get(0);
    }

    @Transactional
    public Tag create(String name, String description) {
        if (name == null || name.isBlank())
            throw new IllegalArgumentException("Tag name is required.");

        Tag existing = findByName(name);
        if (existing != null)
            return null;

        Tag tag = new Tag();
        tag.setName(name.trim());
        tag.setDescription(description);
        tag.setCreatedAt(new Date());
        tag.setVisible(true);
        tag.setSubscribers(new HashSet<>());

        try {
            em.persist(tag);
            em.flush();
            logger.info("Tag created successfully: " + tag.getName());
            return tag;
        } catch (PersistenceException e) {
            throw new IllegalStateException("Error creating tag: " + e.getMessage());
        }
    }

    @Transactional
    public void delete(Long id) {
        Tag tag = em.find(Tag.class, id);
        if (tag == null)
            throw new EntityNotFoundException("Tag not found.");

        if (tag.getDeletedAt() != null)
            throw new IllegalStateException("Tag is already deleted.");

        tag.setVisible(false);
        tag.setDeletedAt(new Date());
        logger.info("Tag marked as deleted: " + tag.getName() + " at " + tag.getDeletedAt());
        try {
            em.merge(tag);
            logger.info("Tag deleted: " + tag.getName());
        } catch (PersistenceException e) {
            throw new IllegalStateException("Error deleting tag: " + e.getMessage());
        }
    }

    @Transactional
    public Tag setVisibility(Long id, boolean visible) {
        Tag tag = em.find(Tag.class, id);
        if (tag == null)
            throw new EntityNotFoundException("Tag not found.");

        tag.setVisible(visible);

        em.merge(tag);
        return tag;
    }

    public List<Tag> getAll() {
        return em.createQuery(
                "SELECT DISTINCT t FROM Tag t LEFT JOIN FETCH t.subscribers " +
                "WHERE t.deletedAt IS NULL ORDER BY t.name", Tag.class)
            .getResultList();
    }

    public List<Tag> getAll(boolean includeDeleted) {
        if (!includeDeleted) {
            return getAll();
        }
        return em.createQuery(
                "SELECT DISTINCT t FROM Tag t LEFT JOIN FETCH t.subscribers ORDER BY t.name", Tag.class)
            .getResultList();
    }

    public List<Tag> search(String query) {
        if (query == null || query.isBlank())
            throw new IllegalArgumentException("Search query is required.");

        String likeQuery = "%" + query.trim().toLowerCase() + "%";

        return em.createQuery(
                "SELECT DISTINCT t FROM Tag t LEFT JOIN FETCH t.subscribers " +
                "WHERE t.deletedAt IS NULL AND (" +
                "LOWER(t.name) LIKE :query OR LOWER(t.description) LIKE :query" +
                ") ORDER BY t.name", Tag.class)
            .setParameter("query", likeQuery)
            .getResultList();
    }

    public List<Tag> search(String query, boolean includeDeleted) {
        if (query == null || query.isBlank())
            throw new IllegalArgumentException("Search query is required.");

        String likeQuery = "%" + query.trim().toLowerCase() + "%";
        String deletedClause = includeDeleted ? "" : "t.deletedAt IS NULL AND ";

        return em.createQuery(
                "SELECT DISTINCT t FROM Tag t LEFT JOIN FETCH t.subscribers " +
                "WHERE " + deletedClause +
                "(LOWER(t.name) LIKE :query OR LOWER(t.description) LIKE :query) " +
                "ORDER BY t.name", Tag.class)
                .setParameter("query", likeQuery)
                .getResultList();
    }

    public List<Tag> findBySubscriber(String username) {
        if (username == null || username.isBlank()) {
            return List.of();
        }

        return em.createQuery(
                "SELECT DISTINCT t FROM Tag t " +
                        "JOIN t.subscribers s " +
                        "LEFT JOIN FETCH t.subscribers " +
                        "WHERE t.deletedAt IS NULL AND s.username = :username " +
                        "ORDER BY t.name",
                Tag.class)
            .setParameter("username", username)
            .getResultList();
    }

    @Transactional
    public Set<Tag> findOrCreateTags(Set<String> tagNames) {
        if (tagNames == null || tagNames.isEmpty()) return Set.of();

        Set<String> cleaned = tagNames.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));

        if (cleaned.isEmpty()) return Set.of();

        Set<Tag> result = new LinkedHashSet<>();
        for (String name : cleaned) {
            Tag existing = findByName(name);
            if (existing != null) {
                result.add(existing);
                continue;
            }
            Tag newTag = new Tag();
            newTag.setName(name);
            newTag.setCreatedAt(new java.util.Date());
            newTag.setSubscribers(new HashSet<>());
            em.persist(newTag);
            result.add(newTag);
            logger.info("Tag created dynamically: " + name);
        }
        return result;
    }

    @Transactional
    public void subscribe(User user, Tag tag) {
        if (user == null)
            throw new IllegalArgumentException("User is required for subscription.");
        if (tag == null)
            throw new IllegalArgumentException("Tag is required for subscription.");

        Tag managedTag = em.find(Tag.class, tag.getId());
        if (managedTag == null)
            throw new EntityNotFoundException("Tag not found.");

        if (managedTag.getSubscribers() == null)
            managedTag.setSubscribers(new HashSet<>());

        if (managedTag.getSubscribers().contains(user)) {
            logger.fine("User '" + user.getUsername() + "' is already subscribed to Tag '" + managedTag.getName() + "'");
            return;
        }

        managedTag.getSubscribers().add(user);
        em.merge(managedTag);
        logger.info("User '" + user.getUsername() + "' subscribed to Tag '" + managedTag.getName() + "'");
    }

    @Transactional
    public void unsubscribe(User user, Tag tag) {
        if (user == null)
            throw new IllegalArgumentException("User is required for unsubscription.");
        if (tag == null)
            throw new IllegalArgumentException("Tag is required for unsubscription.");

        Tag managedTag = em.find(Tag.class, tag.getId());
        if (managedTag == null)
            throw new EntityNotFoundException("Tag not found.");

        if (managedTag.getSubscribers() == null || !managedTag.getSubscribers().contains(user)) {
            logger.fine("User '" + user.getUsername() + "' was not subscribed to Tag '" + managedTag.getName() + "'");
            return;
        }

        managedTag.getSubscribers().remove(user);
        em.merge(managedTag);
        logger.info("User '" + user.getUsername() + "' unsubscribed from Tag '" + managedTag.getName() + "'");
    }

    public List<User> getSubscribers(Tag tag) {
        if (tag == null)
            throw new IllegalArgumentException("Tag cannot be null.");

        Tag managedTag = em.find(Tag.class, tag.getId());
        if (managedTag == null)
            throw new EntityNotFoundException("Tag not found.");

        if (managedTag.getSubscribers() == null || managedTag.getSubscribers().isEmpty())
            return List.of();

        return List.copyOf(managedTag.getSubscribers());
    }
}
