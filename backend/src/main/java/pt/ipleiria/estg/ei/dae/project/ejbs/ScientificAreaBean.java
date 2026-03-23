package pt.ipleiria.estg.ei.dae.project.ejbs;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceException;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.logging.Logger;
import pt.ipleiria.estg.ei.dae.project.entities.ScientificArea;

@Stateless
public class ScientificAreaBean {

    private static final Logger logger = Logger.getLogger(ScientificAreaBean.class.getName());

    @PersistenceContext
    private EntityManager em;

    public ScientificArea find(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Scientific area ID cannot be null.");
        }
        return em.find(ScientificArea.class, id);
    }

    public ScientificArea findByName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Scientific area name cannot be empty.");
        }

        List<ScientificArea> list = em.createQuery(
                "SELECT sa FROM ScientificArea sa WHERE LOWER(sa.name) = LOWER(:name) AND sa.deletedAt IS NULL",
                ScientificArea.class)
            .setParameter("name", name.trim())
            .getResultList();

        return list.isEmpty() ? null : list.get(0);
    }

    @Transactional
    public ScientificArea create(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Scientific area name is required.");
        }

        ScientificArea existing = findByName(name);
        if (existing != null) {
            throw new EntityExistsException("A scientific area with the name '" + name + "' already exists.");
        }

        ScientificArea area = new ScientificArea();
        area.setName(name.trim());

        try {
            em.persist(area);
            em.flush();
            logger.info("Scientific area created successfully: " + area.getName());
            return area;
        } catch (PersistenceException e) {
            throw new IllegalStateException("Error creating scientific area: " + e.getMessage());
        }
    }

    public List<ScientificArea> getAll() {
        return em.createQuery(
                "SELECT sa FROM ScientificArea sa WHERE sa.deletedAt IS NULL ORDER BY sa.name",
                ScientificArea.class)
            .getResultList();
    }

    public List<String> getAllNames() {
        return em.createQuery(
                "SELECT sa.name FROM ScientificArea sa WHERE sa.deletedAt IS NULL ORDER BY sa.name",
                String.class)
            .getResultList();
    }
}
