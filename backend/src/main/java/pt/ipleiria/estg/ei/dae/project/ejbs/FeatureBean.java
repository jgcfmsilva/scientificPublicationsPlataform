package pt.ipleiria.estg.ei.dae.project.ejbs;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import pt.ipleiria.estg.ei.dae.project.entities.Feature;

import java.util.logging.Logger;

@Stateless
public class FeatureBean {

    private static final Logger logger = Logger.getLogger(FeatureBean.class.getName());

    @PersistenceContext
    private EntityManager em;

    public void create(String name, String description) {
        if (name == null || name.isBlank()) {
            logger.warning("Attempted to create a Feature without a name.");
            throw new IllegalArgumentException("Feature name is required.");
        }

        Feature existing = em.find(Feature.class, name);
        if (existing != null) {
            logger.fine("Feature already exists: " + name);
            return;
        }

        Feature feature = new Feature(name.trim(), description);
        em.persist(feature);
        logger.info("Feature created: " + name + " — " + description);
    }

    public Feature find(String name) {
        if (name == null || name.isBlank()) {
            logger.warning("Attempted to find a Feature with an empty name.");
            return null;
        }

        Feature feature = em.find(Feature.class, name);
        logger.fine("Feature lookup '" + name + "' → " + (feature != null ? "found" : "not found"));
        return feature;
    }

    public void flush() {
        em.flush();
        logger.fine("EntityManager synchronized with the database (flush).");
    }
}