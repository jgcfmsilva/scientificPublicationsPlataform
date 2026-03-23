package pt.ipleiria.estg.ei.dae.project.ejbs;

import jakarta.ejb.Stateless;
import jakarta.persistence.*;
import jakarta.transaction.Transactional;
import pt.ipleiria.estg.ei.dae.project.entities.*;
import pt.ipleiria.estg.ei.dae.project.enums.ProcessStatus;
import pt.ipleiria.estg.ei.dae.project.enums.PublicationStatus;
import pt.ipleiria.estg.ei.dae.project.enums.RoleEnum;

import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Logger;

@Stateless
public class PublicationProcessBean {

    private static final Logger logger = Logger.getLogger(PublicationProcessBean.class.getName());

    @PersistenceContext
    private EntityManager em;

    @Transactional
    public PublicationProcess createForPublication(Publication publication, User createdBy) {
       if (publication == null)
        throw new IllegalArgumentException("Publication is required to create a process.");
        
        if (createdBy == null)
            throw new IllegalArgumentException("CreatedBy user is required.");

        PublicationProcess latestProcess = findLatestForPublication(publication.getId());
        boolean lastRejected = latestProcess != null && latestProcess.getStatus() == ProcessStatus.REJECTED;

        ProcessStatus initialStatus = lastRejected ? ProcessStatus.CORRECTED : ProcessStatus.PENDING;

        PublicationProcess process = new PublicationProcess(publication, createdBy, null, null);
        process.setStatus(initialStatus);

        em.persist(process);

        publication.getProcesses().add(process);
        publication.setStatus(PublicationStatus.PENDING_APPROVAL);
        publication.setVisible(false);
        publication.setUpdatedAt(LocalDateTime.now());

        em.merge(publication);

        logger.info("Created new process for publication " + publication.getId() +
                " (status = " + initialStatus + ", user = " + createdBy.getUsername() + ")");
        return process;
    }

    @Transactional
    public void resolveProcess(Long processId, ProcessStatus newStatus, User resolvedBy, String reason, String comments) {
        if (processId == null)
            throw new IllegalArgumentException("Process ID is required.");
        
        if (resolvedBy == null)
            throw new IllegalArgumentException("ResolvedBy user is required.");
        
            if (newStatus == null)
            throw new IllegalArgumentException("New process status is required.");

        PublicationProcess process = em.find(PublicationProcess.class, processId);
        if (process == null)
            throw new EntityNotFoundException("Process not found.");

        if (process.getStatus() != ProcessStatus.PENDING && process.getStatus() != ProcessStatus.CORRECTED)
            throw new IllegalStateException("Only pending or corrected processes can be resolved.");

        Publication publication = process.getPublication();
        if (publication == null)
            throw new EntityNotFoundException("Associated publication not found.");

        switch (newStatus) {
            case APPROVED -> {
                publication.setStatus(PublicationStatus.ACTIVE);
                publication.setVisible(true);
                process.setStatus(ProcessStatus.APPROVED);
            }
            case REJECTED -> {
                if (reason == null || reason.isBlank())
                    throw new IllegalArgumentException("Rejection reason is required.");
                publication.setStatus(PublicationStatus.REJECTED);
                publication.setVisible(false);
                process.setStatus(ProcessStatus.REJECTED);
                process.setReason(reason);
            }
            default -> throw new IllegalArgumentException("Unsupported status transition: " + newStatus);
        }

        process.setResolvedBy(resolvedBy);
        process.setResolvedAt(LocalDateTime.now());
        process.setComments(comments);

        publication.setUpdatedAt(LocalDateTime.now());
        em.merge(publication);
        em.merge(process);

        logger.info("Process " + processId + " resolved as " + newStatus +
                " by " + resolvedBy.getUsername());
    }

    public List<PublicationProcess> findProcessesWithFilters(
            ProcessStatus status,
            Long publicationId,
            String createdBy,
            String resolvedBy,
            String sort,
            String order,
            User requester,
            RoleEnum role
    ) {
        StringBuilder jpql = new StringBuilder("""
            SELECT DISTINCT p FROM PublicationProcess p
            LEFT JOIN FETCH p.publication
            LEFT JOIN FETCH p.createdBy
            LEFT JOIN FETCH p.resolvedBy
            LEFT JOIN FETCH p.changeLog
            WHERE 1=1
        """);

        if (status != null)
            jpql.append(" AND p.status = :status");
        if (publicationId != null)
            jpql.append(" AND p.publication.id = :publicationId");
        if (createdBy != null && !createdBy.isBlank())
            jpql.append(" AND LOWER(p.createdBy.username) = LOWER(:createdBy)");
        if (resolvedBy != null && !resolvedBy.isBlank())
            jpql.append(" AND LOWER(p.resolvedBy.username) = LOWER(:resolvedBy)");

        if (role == RoleEnum.COLABORADOR) {
            jpql.append(" AND p.createdBy.id = :requesterId");
        }

        jpql.append(" ORDER BY p.")
            .append(sort.equalsIgnoreCase("resolvedAt") ? "resolvedAt" : "createdAt")
            .append(" ")
            .append(order.equalsIgnoreCase("asc") ? "ASC" : "DESC");

        var query = em.createQuery(jpql.toString(), PublicationProcess.class);

        if (status != null) query.setParameter("status", status);
        if (publicationId != null) query.setParameter("publicationId", publicationId);
        if (createdBy != null && !createdBy.isBlank()) query.setParameter("createdBy", createdBy);
        if (resolvedBy != null && !resolvedBy.isBlank()) query.setParameter("resolvedBy", resolvedBy);
        if (role == RoleEnum.COLABORADOR) query.setParameter("requesterId", requester.getId());

        return query.getResultList();
    }


    public List<PublicationProcess> getProcessesForPublication(Long publicationId) {
        if (publicationId == null)
            throw new IllegalArgumentException("Publication ID is required.");

        return em.createNamedQuery("PublicationProcess.findByPublicationId", PublicationProcess.class)
                .setParameter("id", publicationId)
                .getResultList();
    }

    public List<PublicationProcess> getProcessesByStatus(ProcessStatus status) {
        if (status == null)
            throw new IllegalArgumentException("Status is required.");

        return em.createQuery("""
                SELECT DISTINCT p FROM PublicationProcess p
                LEFT JOIN FETCH p.publication
                LEFT JOIN FETCH p.createdBy
                LEFT JOIN FETCH p.resolvedBy
                LEFT JOIN FETCH p.changeLog
                WHERE p.status = :status
                ORDER BY p.createdAt DESC
                """, PublicationProcess.class)
                .setParameter("status", status)
                .getResultList();
    }

    @Transactional
    public PublicationProcess createAutomaticProcessForUpdate(Publication publication, User updatedBy) {
        if (publication == null)
            throw new IllegalArgumentException("Publication is required.");
        if (updatedBy == null)
            throw new IllegalArgumentException("UpdatedBy user is required.");

        PublicationProcess lastProcess = em.createQuery("""
            SELECT p FROM PublicationProcess p
            WHERE p.publication.id = :pubId
            ORDER BY p.createdAt DESC
        """, PublicationProcess.class)
        .setParameter("pubId", publication.getId())
        .setMaxResults(1)
        .getResultStream()
        .findFirst()
        .orElse(null);

        if (lastProcess == null || lastProcess.getStatus() != ProcessStatus.REJECTED) {
            logger.info(String.format(
                "No corrected process created for publication %d (last status = %s).",
                publication.getId(),
                lastProcess == null ? "none" : lastProcess.getStatus()
            ));
            return null;
        }

        ProcessStatus newStatus = ProcessStatus.CORRECTED;

        PublicationProcess process = new PublicationProcess(publication, updatedBy, null, null);
        process.setStatus(newStatus);
        em.persist(process);

        publication.getProcesses().add(process);
        publication.setStatus(PublicationStatus.PENDING_APPROVAL);
        publication.setVisible(false);
        publication.setUpdatedAt(LocalDateTime.now());

        em.merge(publication);

        logger.info(String.format(
            "Created new process (%s) for publication %d by %s",
            newStatus, publication.getId(), updatedBy.getUsername()
        ));

        return process;
    }

    public PublicationProcess findById(Long id) {
        if (id == null)
            throw new IllegalArgumentException("Process ID is required.");

        List<PublicationProcess> results = em.createQuery("""
                SELECT DISTINCT p FROM PublicationProcess p
                LEFT JOIN FETCH p.publication
                LEFT JOIN FETCH p.createdBy
                LEFT JOIN FETCH p.resolvedBy
                LEFT JOIN FETCH p.changeLog
                WHERE p.id = :id
            """, PublicationProcess.class)
            .setParameter("id", id)
            .getResultList();

        return results.isEmpty() ? null : results.get(0);
    }

    public PublicationProcess findLatestForPublication(Long publicationId) {
        if (publicationId == null) {
            throw new IllegalArgumentException("Publication ID is required.");
        }

        return em.createQuery("""
                SELECT p FROM PublicationProcess p
                WHERE p.publication.id = :id
                ORDER BY p.createdAt DESC
            """, PublicationProcess.class)
            .setParameter("id", publicationId)
            .setMaxResults(1)
            .getResultStream()
            .findFirst()
            .orElse(null);
    }
}
