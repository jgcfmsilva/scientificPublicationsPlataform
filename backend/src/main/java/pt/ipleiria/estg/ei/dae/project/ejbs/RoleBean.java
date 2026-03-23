package pt.ipleiria.estg.ei.dae.project.ejbs;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import pt.ipleiria.estg.ei.dae.project.entities.Feature;
import pt.ipleiria.estg.ei.dae.project.entities.Role;
import pt.ipleiria.estg.ei.dae.project.enums.RoleEnum;

import java.util.HashSet;
import java.util.List;
import java.util.logging.Logger;

@Stateless
public class RoleBean {

    private static final Logger logger = Logger.getLogger(RoleBean.class.getName());

    @PersistenceContext
    private EntityManager em;

    @Transactional
    public Role create(RoleEnum roleEnum, String label) {
        Role existing = getByEnum(roleEnum);
        if (existing != null) {
            logger.info("Role already exists: " + roleEnum.getValue());
            return existing;
        }
        return create(roleEnum.getValue(), label);
    }

    @Transactional
    public Role create(String roleValue, String label) {
        if (roleValue == null || roleValue.isBlank())
            throw new IllegalArgumentException("Role name is required.");

        Role existing = getByName(roleValue);
        if (existing != null) {
            logger.info("Role already exists: " + roleValue);
            return existing;
        }

        Role role = new Role(roleValue, label);
        role.setFeatures(new HashSet<>());
        em.persist(role);
        logger.info("New role created: " + roleValue + " (" + label + ")");
        return role;
    }

    @Transactional
    public void update(Role role) {
        if (role == null) throw new IllegalArgumentException("Role cannot be null.");
        if (role.getFeatures() == null) role.setFeatures(new HashSet<>());
        em.merge(role);
        logger.info("Role updated: " + role.getName());
    }

    public Role getByEnum(RoleEnum roleEnum) {
        if (roleEnum == null) return null;
        List<Role> result = em.createQuery(
                "SELECT DISTINCT r FROM Role r LEFT JOIN FETCH r.features LEFT JOIN FETCH r.users WHERE r.name = :roleValue",
                Role.class)
                .setParameter("roleValue", roleEnum.getValue())
                .getResultList();
        Role role = result.isEmpty() ? null : result.get(0);
        logger.fine("Lookup by enum: " + roleEnum + " → " + (role != null ? "found" : "not found"));
        return role;
    }

    public Role getByName(String name) {
        if (name == null || name.isBlank()) return null;
        List<Role> result = em.createQuery(
                "SELECT DISTINCT r FROM Role r LEFT JOIN FETCH r.features LEFT JOIN FETCH r.users WHERE LOWER(r.name) = LOWER(:name)",
                Role.class)
                .setParameter("name", name)
                .getResultList();
        Role role = result.isEmpty() ? null : result.get(0);
        logger.fine("Lookup by name: " + name + " → " + (role != null ? "found" : "not found"));
        return role;
    }

    public Role find(String roleValue) {
        if (roleValue == null) return null;
        List<Role> result = em.createQuery(
                "SELECT DISTINCT r FROM Role r LEFT JOIN FETCH r.features LEFT JOIN FETCH r.users WHERE r.name = :name",
                Role.class)
                .setParameter("name", roleValue)
                .getResultList();
        Role role = result.isEmpty() ? null : result.get(0);
        logger.fine("Lookup by value: " + roleValue + " → " + (role != null ? "found" : "not found"));
        return role;
    }

    public Role findRole(RoleEnum roleEnum) {
        return getByEnum(roleEnum);
    }

    public List<Role> getAll() {
        List<Role> roles = em.createQuery(
                "SELECT DISTINCT r FROM Role r LEFT JOIN FETCH r.features LEFT JOIN FETCH r.users ORDER BY r.name",
                Role.class)
                .getResultList();
        roles.forEach(r -> {
            r.getFeatures().size();
            r.getUsers().size();
        });
        logger.info("Total roles loaded: " + roles.size());
        return roles;
    }

    @Transactional
    public void deleteRole(RoleEnum roleEnum) {
        if (roleEnum == null) return;
        delete(roleEnum.getValue());
    }

    @Transactional
    public void delete(String roleValue) {
        Role role = find(roleValue);
        if (role != null) {
            em.remove(role);
            logger.info("Role deleted: " + roleValue);
        } else {
            logger.warning("Attempted to delete a non-existing role: " + roleValue);
        }
    }

    @Transactional
    public void addFeature(Role role, Feature feature) {
        if (role == null || feature == null) return;
        Role managedRole = em.find(Role.class, role.getName());
        if (managedRole == null) throw new IllegalArgumentException("Role not found.");
        if (!managedRole.getFeatures().contains(feature)) {
            managedRole.getFeatures().add(feature);
            em.merge(managedRole);
            logger.info("Feature '" + feature.getName() + "' added to role " + role.getName());
        }
    }

    @Transactional
    public void removeFeature(Role role, Feature feature) {
        if (role == null || feature == null) return;
        Role managedRole = em.find(Role.class, role.getName());
        if (managedRole == null) throw new IllegalArgumentException("Role not found.");
        if (managedRole.getFeatures().remove(feature)) {
            em.merge(managedRole);
            logger.info("Feature '" + feature.getName() + "' removed from role " + role.getName());
        }
    }
}