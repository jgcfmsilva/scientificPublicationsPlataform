package pt.ipleiria.estg.ei.dae.project.ejbs;

import jakarta.annotation.Resource;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Status;
import jakarta.transaction.Synchronization;
import jakarta.transaction.TransactionSynchronizationRegistry;
import jakarta.transaction.Transactional;
import pt.ipleiria.estg.ei.dae.project.entities.*;
import pt.ipleiria.estg.ei.dae.project.enums.CommentTypeEnum;
import pt.ipleiria.estg.ei.dae.project.enums.ProcessStatus;
import pt.ipleiria.estg.ei.dae.project.enums.PublicationStatus;
import pt.ipleiria.estg.ei.dae.project.enums.RoleEnum;
import pt.ipleiria.estg.ei.dae.project.dtos.PublicationUpdateRequestDTO;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@Stateless
public class PublicationBean {

    private static final Logger logger = Logger.getLogger(PublicationBean.class.getName());

    @PersistenceContext
    private EntityManager em;

    @EJB
    private TagBean tagBean;

    @EJB
    private UserBean userBean;

    @EJB
    private NotificationBean notificationBean;

    @EJB
    private CommentBean commentBean;

    @EJB
    private AIBean aiBean;

    @EJB
    private ChangeLogBean changeLogBean;
    
    @EJB
    private PublicationProcessBean processBean;

    @Resource
    private TransactionSynchronizationRegistry tsr;

    
    @Transactional
    public Publication createPublicationFromFile(
            String title,
            InputStream file,
            String fileName,
            String fileType,
            String scientificArea,
            String username
    ) throws IOException {
        return createPublicationFromFile(title, file, fileName, fileType, scientificArea, username, true);
    }

    @Transactional
    public Publication createPublicationFromFile(
            String title,
            InputStream file,
            String fileName,
            String fileType,
            String scientificArea,
            String username,
            boolean enqueueAiTasks
    ) throws IOException {
        validatePublicationArgs(title, scientificArea, username);
        if (file == null)
            throw new IllegalArgumentException("File is required.");

        User createdBy = userBean.findByUsername(username);
        if (createdBy == null)
            throw new EntityNotFoundException("User not found.");

        String author = createdBy.getName() != null ? createdBy.getName() : createdBy.getUsername();
        String filePath = saveFile(file, fileName);

        Publication publication = new Publication(title, author, filePath, fileType, scientificArea, createdBy);
        publication.setStatus(PublicationStatus.PENDING_AUTHOR);
        publication.setVisible(false);
        if (enqueueAiTasks) {
            publication.setAbstractText("Resumo em processamento pela IA...");
        } else {
            publication.setAbstractText("Resumo indisponivel para este tipo de ficheiro.");
        }

        em.persist(publication);
        em.flush();

        logger.info("Publication created (file-based): " + title);
        changeLogBean.create(publication, createdBy, "[]", "Publicação criada a partir de ficheiro.", "CREATE");

        ensureUserSubscribedToPublicationTags(publication, createdBy);
        boolean creatorCanModerate = createdBy.getRole() == RoleEnum.ADMIN || createdBy.getRole() == RoleEnum.RESPONSAVEL;
        if (!creatorCanModerate && publication.getStatus() == PublicationStatus.PENDING_APPROVAL) {
            processBean.createForPublication(publication, createdBy);
        }
        notificationBean.notifyAdmins("New publication uploaded: " + title);

        if (enqueueAiTasks) {
            tsr.registerInterposedSynchronization(new Synchronization() {
                @Override
                public void beforeCompletion() {}

                @Override
                public void afterCompletion(int status) {
                    if (status == Status.STATUS_COMMITTED) {
                        aiBean.generateSummaryForPublicationAsync(publication.getId());
                    }
                }
            });
        }

        return publication;
    }

   
    @Transactional
    public Publication createPublicationFromText(String title, String textContent, String scientificArea, String username) {
        return createPublicationFromText(title, textContent, scientificArea, username, true);
    }

    @Transactional
    public Publication createPublicationFromText(
            String title,
            String textContent,
            String scientificArea,
            String username,
            boolean enqueueAiTasks
    ) {
        validatePublicationArgs(title, scientificArea, username);
        if (textContent == null || textContent.isBlank())
            throw new IllegalArgumentException("Text content is required.");

        User createdBy = userBean.findByUsername(username);
        if (createdBy == null)
            throw new EntityNotFoundException("User not found.");

        String author = createdBy.getName() != null ? createdBy.getName() : createdBy.getUsername();

        Publication publication = new Publication(title, author, textContent, scientificArea, createdBy);
        publication.setStatus(PublicationStatus.PENDING_AUTHOR);
        publication.setVisible(false);
        publication.setAbstractText("Resumo em processamento pela IA...");

        em.persist(publication);
        em.flush();

        logger.info("Publication created (text-based): " + title);
        changeLogBean.create(publication, createdBy, "[]", "Publicação criada manualmente.", "CREATE");

        ensureUserSubscribedToPublicationTags(publication, createdBy);
        boolean creatorCanModerate = createdBy.getRole() == RoleEnum.ADMIN || createdBy.getRole() == RoleEnum.RESPONSAVEL;
        if (!creatorCanModerate && publication.getStatus() == PublicationStatus.PENDING_APPROVAL) {
            processBean.createForPublication(publication, createdBy);
        }
        notificationBean.notifyAdmins("New publication uploaded: " + title);

        if (enqueueAiTasks) {
            tsr.registerInterposedSynchronization(new Synchronization() {
                @Override
                public void beforeCompletion() {}

                @Override
                public void afterCompletion(int status) {
                    if (status == Status.STATUS_COMMITTED) {
                        aiBean.generateSummaryFromTextAsync(publication.getId(), textContent);
                    }
                }
            });
        }

        return publication;
    }

    private void validatePublicationArgs(String title, String scientificArea, String username) {
        if (title == null || title.isBlank())
            throw new IllegalArgumentException("Title is required.");
        if (scientificArea == null || scientificArea.isBlank())
            throw new IllegalArgumentException("Scientific area is required.");
        if (username == null)
            throw new IllegalArgumentException("Authenticated user is required.");
    }

    private void ensureUserSubscribedToPublicationTags(Publication publication, User user) {
        if (publication == null || user == null) return;
        if (publication.getTags() == null || publication.getTags().isEmpty()) return;

        for (Tag tag : publication.getTags()) {
            tagBean.subscribe(user, tag);
        }
    }

   
    @Transactional
    public Publication updatePublication(Long id, String username, RoleEnum role, PublicationUpdateRequestDTO req) {
        return updatePublicationInternal(id, username, role, req, null, null, null);
    }

    @Transactional
    public Publication updatePublicationWithFile(
            Long id,
            String username,
            RoleEnum role,
            PublicationUpdateRequestDTO req,
            InputStream file,
            String fileName,
            String fileType
    ) {
        return updatePublicationInternal(id, username, role, req, file, fileName, fileType);
    }

    private Publication updatePublicationInternal(
            Long id,
            String username,
            RoleEnum role,
            PublicationUpdateRequestDTO req,
            InputStream file,
            String fileName,
            String fileType
    ) {
        Publication pub = find(id);
        if (pub == null)
            throw new EntityNotFoundException("Publication not found.");

        PublicationStatus previousStatus = pub.getStatus();

        boolean isOwner = pub.getCreatedBy().getUsername().equals(username);
        boolean canModerate = (role == RoleEnum.ADMIN || role == RoleEnum.RESPONSAVEL);
        boolean submit = Boolean.TRUE.equals(req.getSubmit());

        if (!isOwner && !canModerate)
            throw new SecurityException("You don't have permission to modify this publication.");

        Map<String, Object[]> changes = new LinkedHashMap<>();
        boolean notifyTags = false;
        boolean fileUpdated = false;
        boolean contentUpdated = false;
        String updatedContent = null;

        if (file != null || fileName != null) {
            if (file == null || fileName == null || fileName.isBlank()) {
                throw new IllegalArgumentException("File and filename are required.");
            }
            if (pub.getFilePath() == null || pub.getFilePath().isBlank()) {
                throw new IllegalArgumentException("Cannot update file for text-based publication.");
            }
            String oldFileName = pub.getFilePath() == null
                    ? ""
                    : Paths.get(pub.getFilePath()).getFileName().toString();
            try {
                String newFilePath = saveFile(file, fileName);
                pub.setFilePath(newFilePath);
                if (fileType != null && !fileType.isBlank()) {
                    pub.setFileType(fileType);
                }
                pub.setContentText(null);
                changes.put("file", new Object[]{oldFileName, fileName});
                fileUpdated = true;
            } catch (IOException e) {
                throw new IllegalStateException("Unable to save publication file: " + e.getMessage(), e);
            }
        }

        if (req.getTitle() != null && !req.getTitle().equals(pub.getTitle())) {
            changes.put("title", new Object[]{pub.getTitle(), req.getTitle()});
            pub.setTitle(req.getTitle());
        }

        if (req.getAbstractText() != null && !req.getAbstractText().equals(pub.getAbstractText())) {
            changes.put("abstractText", new Object[]{pub.getAbstractText(), req.getAbstractText()});
            pub.setAbstractText(req.getAbstractText());
        }

        if (req.getContentText() != null && !req.getContentText().equals(pub.getContentText())) {
            if (req.getContentText().isBlank()) {
                throw new IllegalArgumentException("Text content is required.");
            }
            if (pub.getFilePath() != null && !pub.getFilePath().isBlank()) {
                throw new IllegalArgumentException("Cannot update text content for file-based publication.");
            }
            changes.put("contentText", new Object[]{pub.getContentText(), req.getContentText()});
            pub.setContentText(req.getContentText());
            contentUpdated = true;
            updatedContent = req.getContentText();
        }

        if (req.getScientificArea() != null && !req.getScientificArea().equals(pub.getScientificArea())) {
            changes.put("scientificArea", new Object[]{pub.getScientificArea(), req.getScientificArea()});
            pub.setScientificArea(req.getScientificArea());
        }

        if (req.getTags() != null && !req.getTags().isEmpty()) {
            Set<String> oldTags = pub.getTags() == null
                    ? Set.of()
                    : pub.getTags().stream()
                            .map(Tag::getName)
                            .collect(Collectors.toCollection(LinkedHashSet::new));
            Set<Tag> tags = tagBean.findOrCreateTags(Set.copyOf(req.getTags()));
            Set<String> newTags = tags.stream()
                    .map(Tag::getName)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            pub.setTags(tags);
            changes.put("tags", new Object[]{oldTags.toString(), newTags.toString()});
            notifyTags = newTags.stream().anyMatch(t -> !oldTags.contains(t));
        }

        if (canModerate) {
            if (req.getVisible() != null) {
                changes.put("visible", new Object[]{pub.isVisible(), req.getVisible()});
                pub.setVisible(req.getVisible());
            }
            if (req.getShowComments() != null) {
                changes.put("showComments", new Object[]{pub.isShowComments(), req.getShowComments()});
                pub.setShowComments(req.getShowComments());
            }
            if (req.getShowTags() != null) {
                changes.put("showTags", new Object[]{pub.isShowTags(), req.getShowTags()});
                pub.setShowTags(req.getShowTags());
            }
            if (req.getStatus() != null && req.getStatus() != pub.getStatus()) {
                changes.put("status", new Object[]{pub.getStatus(), req.getStatus()});
                pub.setStatus(req.getStatus());
            }
        } else {
            if (req.getVisible() != null || req.getShowComments() != null ||
                req.getShowTags() != null || req.getArchived() != null || req.getStatus() != null)
                throw new SecurityException("Only admin or responsável can change visibility or status.");
        }

        boolean shouldRegenerateSummary = fileUpdated || contentUpdated;
        if (shouldRegenerateSummary) {
            pub.setAbstractText("Resumo em processamento pela IA...");
        }

        pub.setUpdatedAt(java.time.LocalDateTime.now());

        try {
            em.merge(pub);
        } catch (jakarta.persistence.OptimisticLockException e) {
            throw new IllegalStateException("Publication was updated by another transaction. Please reload and try again.");
        }

        if (shouldRegenerateSummary) {
            final Long pubId = pub.getId();
            final boolean regenerateFromFile = fileUpdated;
            final String regenerateText = contentUpdated ? updatedContent : null;
            tsr.registerInterposedSynchronization(new Synchronization() {
                @Override
                public void beforeCompletion() {}

                @Override
                public void afterCompletion(int status) {
                    if (status != Status.STATUS_COMMITTED) return;
                    if (regenerateFromFile) {
                        aiBean.generateSummaryForPublicationAsync(pubId);
                    } else if (regenerateText != null) {
                        aiBean.generateSummaryFromTextAsync(pubId, regenerateText);
                    }
                }
            });
        }

        User user = userBean.findByUsername(username);
        boolean tagsChanged = changes.containsKey("tags");
        String fieldsJson = changes.isEmpty() ? "[]" : buildFieldsJson(changes);
        ChangeLog changeLog = null;

        if (submit) {
            String description = changes.isEmpty()
                    ? "Publicação submetida para revisão."
                    : "Publicação atualizada e submetida para revisão.";
            changeLog = changeLogBean.create(pub, user, fieldsJson, description, "SUBMIT");
        } else if (!changes.isEmpty()) {
            changeLog = changeLogBean.create(pub, user, fieldsJson, "Publicação atualizada.", "UPDATE");
        }

        if (tagsChanged) {
            ensureUserSubscribedToPublicationTags(pub, user);
        }
        if (notifyTags) {
            notificationBean.notifyTagSubscribers(pub);
        }

        PublicationProcess process = null;
        if (submit) {
            if (!canModerate) {
                process = processBean.createForPublication(pub, user);
                if (process != null && changeLog != null) {
                    process.setChangeLog(changeLog);
                    em.merge(process);
                }
            }
            logger.info("Publication updated (submit): ID " + id + " by user " + username);
            return pub;
        }

        PublicationStatus currentStatus = pub.getStatus();
        boolean becamePendingApproval = previousStatus != PublicationStatus.PENDING_APPROVAL
                && currentStatus == PublicationStatus.PENDING_APPROVAL;

        if (!canModerate) {
            if (becamePendingApproval) {
                process = processBean.createForPublication(pub, user);
            } else if (currentStatus != PublicationStatus.PENDING_AUTHOR) {
                process = processBean.createAutomaticProcessForUpdate(pub, user);
            }
        }
        if (process != null && changeLog != null) {
            process.setChangeLog(changeLog);
            em.merge(process);
        }
        logger.info("Publication updated: ID " + id + " by user " + username);
        return pub;
    }

    @Transactional
    public Publication replacePublicationTags(Long id, Set<String> tagNames, String username, RoleEnum role) {
        if (tagNames == null) {
            throw new IllegalArgumentException("Tag list is required.");
        }

        Publication pub = find(id);
        if (pub == null) {
            throw new EntityNotFoundException("Publication not found.");
        }

        boolean isOwner = pub.getCreatedBy() != null && pub.getCreatedBy().getUsername().equals(username);
        boolean canModerate = (role == RoleEnum.ADMIN || role == RoleEnum.RESPONSAVEL);
        if (!isOwner && !canModerate) {
            throw new SecurityException("You don't have permission to modify this publication.");
        }

        Set<String> oldTags = pub.getTags() == null
                ? Set.of()
                : pub.getTags().stream()
                        .map(Tag::getName)
                        .collect(Collectors.toCollection(LinkedHashSet::new));

        Set<Tag> newTags = tagBean.findOrCreateTags(tagNames);
        Set<String> newTagNames = newTags.stream()
                .map(Tag::getName)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        if (oldTags.equals(newTagNames)) {
            return pub;
        }

        pub.setTags(newTags);
        pub.setUpdatedAt(java.time.LocalDateTime.now());
        em.merge(pub);

        User user = userBean.findByUsername(username);
        Map<String, Object[]> changes = new LinkedHashMap<>();
        changes.put("tags", new Object[]{oldTags.toString(), newTagNames.toString()});
        String fieldsJson = buildFieldsJson(changes);
        changeLogBean.create(pub, user, fieldsJson, "Tags substituidas.", "UPDATE_TAGS");

        boolean notifyTags = newTagNames.stream().anyMatch(t -> !oldTags.contains(t));
        if (notifyTags) {
            notificationBean.notifyTagSubscribers(pub);
        }

        if (!canModerate && pub.getStatus() != PublicationStatus.PENDING_AUTHOR) {
            processBean.createAutomaticProcessForUpdate(pub, user);
        }

        logger.info("Publication tags replaced: ID " + id + " by user " + username);
        return pub;
    }

    public List<Publication> findByCreator(String username) {
        if (username == null || username.isBlank()) {
            return List.of();
        }

        return em.createQuery(
                        "SELECT DISTINCT p FROM Publication p " +
                                "LEFT JOIN FETCH p.tags " +
                                "LEFT JOIN FETCH p.comments " +
                                "LEFT JOIN FETCH p.comments.author " +
                                "LEFT JOIN FETCH p.ratings " +
                                "LEFT JOIN FETCH p.createdBy " +
                                "WHERE p.deletedAt IS NULL AND p.createdBy.username = :username " +
                                "ORDER BY p.createdAt DESC",
                        Publication.class)
                .setParameter("username", username)
                .getResultList();
    }

    private String buildFieldsJson(Map<String, Object[]> changes) {
        if (changes == null || changes.isEmpty()) return "[]";
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (Map.Entry<String, Object[]> entry : changes.entrySet()) {
            Object[] values = entry.getValue();
            String oldValue = values != null && values.length > 0 ? String.valueOf(values[0]) : "";
            String newValue = values != null && values.length > 1 ? String.valueOf(values[1]) : "";
            if (!first) sb.append(",");
            sb.append("{\"field\":\"")
                    .append(escapeJson(entry.getKey()))
                    .append("\",\"oldValue\":\"")
                    .append(escapeJson(oldValue))
                    .append("\",\"newValue\":\"")
                    .append(escapeJson(newValue))
                    .append("\"}");
            first = false;
        }
        sb.append("]");
        return sb.toString();
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    @Transactional
    public void togglePublicationVisibility(Long id, boolean visible) {
        Publication pub = find(id);
        if (pub == null)
            throw new EntityNotFoundException("Publication not found.");

        pub.setVisible(visible);
        pub.setUpdatedAt(LocalDateTime.now());

        try {
            em.merge(pub);
        } catch (jakarta.persistence.OptimisticLockException e) {
            throw new IllegalStateException("Publication was updated by another transaction. Please reload and try again.");
        }
        logger.info("Publication visibility updated: ID " + id + " -> visible=" + visible);
    }

  
    @Transactional
    public void approvePublication(Long id, String username) {
        Publication pub = find(id);
        if (pub == null)
            throw new EntityNotFoundException("Publication not found.");

        if (pub.getStatus() != PublicationStatus.PENDING_APPROVAL)
            throw new IllegalStateException("Only publications pending approval can be approved.");

        PublicationStatus oldStatus = pub.getStatus();
        pub.setStatus(PublicationStatus.ACTIVE);
        pub.setUpdatedAt(LocalDateTime.now());
        em.merge(pub);

        String fieldsJson = String.format("[{\"field\":\"status\",\"oldValue\":\"%s\",\"newValue\":\"%s\"}]",
                oldStatus, pub.getStatus());
        User user = userBean.findByUsername(username);
        changeLogBean.create(pub, user, fieldsJson, "Publicação aprovada.", "UPDATE");
    }

    @Transactional
    public void rejectPublication(Long id, String username) {
        Publication pub = find(id);
        if (pub == null)
            throw new EntityNotFoundException("Publication not found.");

        PublicationStatus oldStatus = pub.getStatus();
        pub.setStatus(PublicationStatus.REJECTED);
        pub.setUpdatedAt(LocalDateTime.now());
        em.merge(pub);

        String fieldsJson = String.format("[{\"field\":\"status\",\"oldValue\":\"%s\",\"newValue\":\"%s\"}]",
                oldStatus, pub.getStatus());
        User user = userBean.findByUsername(username);
        changeLogBean.create(pub, user, fieldsJson, "Publicação rejeitada.", "UPDATE");
    }

    @Transactional
    public void deletePublication(Long id, String username) {
        Publication pub = find(id);
        if (pub == null)
            throw new EntityNotFoundException("Publication not found.");

        pub.setDeletedAt(LocalDateTime.now());
        pub.setVisible(false);
        pub.setUpdatedAt(LocalDateTime.now());
        em.merge(pub);

        User user = userBean.findByUsername(username);
        changeLogBean.create(pub, user, "[]", "Publicação eliminada.", "DELETE");

        logger.info("Publication deleted: ID " + id + " by " + username);
    }

   
    public Publication find(Long id) {
        if (id == null) return null;
        List<Publication> pubs = em.createQuery(
                        "SELECT DISTINCT p FROM Publication p " +
                                "LEFT JOIN FETCH p.tags " +
                                "LEFT JOIN FETCH p.comments " +
                                "LEFT JOIN FETCH p.ratings " +
                                "LEFT JOIN FETCH p.createdBy " +
                                "LEFT JOIN FETCH p.processes " +
                                "WHERE p.id = :id AND p.deletedAt IS NULL", Publication.class)
                .setParameter("id", id)
                .getResultList();
        if (pubs.isEmpty()) return null;

        Publication pub = pubs.get(0);
        List<Comment> comments = findCommentsByPublicationId(id, true);
        pub.getComments().clear();
        pub.getComments().addAll(comments);
        return pub;
    }

    public List<Publication> findAllVisible() {
        return em.createQuery(
            "SELECT DISTINCT p FROM Publication p " +
            "LEFT JOIN FETCH p.tags " +
            "LEFT JOIN FETCH p.comments " +
            "LEFT JOIN FETCH p.comments.author " +
            "LEFT JOIN FETCH p.ratings " +
            "WHERE p.visible = TRUE AND p.deletedAt IS NULL " +
            "ORDER BY p.createdAt DESC",
            Publication.class)
            .getResultList();
    }

    public double averageRating(Long publicationId) {
        if (publicationId == null) return 0.0;

        Publication pub = em.find(Publication.class, publicationId);
        if (pub == null || pub.getRatings().isEmpty()) {
            return 0.0;
        }

        return pub.getRatings().stream()
                .mapToInt(Rating::getValue)
                .average()
                .orElse(0.0);
    }

    public List<Publication> searchPublications(
        String title, String author, String tag, String scientificArea, String status,
        String startDate, String endDate,
        String username, String role,
        String filterBy, Double min, Double max,
        String orderBy, String orderDir,
        Integer page, Integer pageSize
    ) {
        boolean isModerator = RoleEnum.ADMIN.getValue().equals(role) || RoleEnum.RESPONSAVEL.getValue().equals(role);

        StringBuilder jpql = new StringBuilder(
                "SELECT DISTINCT p FROM Publication p " +
                "LEFT JOIN FETCH p.tags " +
                "LEFT JOIN FETCH p.comments " +
                "LEFT JOIN FETCH p.comments.author " +
                "LEFT JOIN FETCH p.ratings " +
                "LEFT JOIN FETCH p.createdBy " +
                "WHERE p.deletedAt IS NULL "
        );

        Map<String, Object> params = new HashMap<>();
        List<String> conditions = new ArrayList<>();

        if (title != null && !title.isBlank()) {
            conditions.add("LOWER(p.title) LIKE LOWER(:title)");
            params.put("title", "%" + title.trim() + "%");
        }

        if (author != null && !author.isBlank()) {
            conditions.add("LOWER(p.author) LIKE LOWER(:author)");
            params.put("author", "%" + author.trim() + "%");
        }

        if (tag != null && !tag.isBlank()) {
            conditions.add("EXISTS (SELECT t FROM p.tags t WHERE LOWER(t.name) LIKE LOWER(:tag))");
            params.put("tag", "%" + tag.trim() + "%");
        }

        if (scientificArea != null && !scientificArea.isBlank()) {
            conditions.add("LOWER(p.scientificArea) LIKE LOWER(:scientificArea)");
            params.put("scientificArea", "%" + scientificArea.trim() + "%");
        }

        if (status != null && !status.isBlank() && isModerator) {
            try {
                PublicationStatus parsedStatus = PublicationStatus.valueOf(status.toUpperCase());
                conditions.add("p.status = :status");
                params.put("status", parsedStatus);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid status value: " + status);
            }
        }

        if (startDate != null && !startDate.isBlank() && endDate != null && !endDate.isBlank()) {
            LocalDate start = LocalDate.parse(startDate);
            LocalDate end = LocalDate.parse(endDate);
            conditions.add("p.createdAt BETWEEN :start AND :end");
            params.put("start", start.atStartOfDay());
            params.put("end", end.atTime(23, 59, 59));
        }

        if (!isModerator) {
            params.put("activeStatus", PublicationStatus.ACTIVE);
            params.put("username", username);
            conditions.add("((p.visible = TRUE AND p.status = :activeStatus) OR p.createdBy.username = :username)");
        }

        if (!conditions.isEmpty()) {
            jpql.append("AND ").append(String.join(" AND ", conditions)).append(" ");
        }

        jpql.append("ORDER BY p.createdAt DESC");

        var query = em.createQuery(jpql.toString(), Publication.class);
        params.forEach(query::setParameter);

        List<Publication> publications = query.getResultList();

        for (Publication p : publications) {
            List<Comment> comments = findCommentsByPublicationId(p.getId(), isModerator);
            p.getComments().clear();
            p.getComments().addAll(comments);

        }

        if (filterBy != null && min != null && max != null) {
            publications = publications.stream()
                    .filter(p -> {
                        double value;
                        return switch (filterBy.toLowerCase()) {
                            case "rating_average" -> {
                                value = p.getRatings().stream().mapToInt(Rating::getValue).average().orElse(0.0);
                                yield value >= min && value <= max;
                            }
                            case "comment_number" -> {
                                value = p.getComments().size();
                                yield value >= min && value <= max;
                            }
                            case "rating_number" -> {
                                value = p.getRatings().size();
                                yield value >= min && value <= max;
                            }
                            default -> true;
                        };
                    })
                    .toList();
        }

        if (orderBy != null && !orderBy.isBlank()) {
            boolean asc = orderDir != null && orderDir.equalsIgnoreCase("ASC");

            Comparator<Publication> comparator = switch (orderBy.toLowerCase()) {
                case "rating_average" -> Comparator.comparingDouble(
                        p -> p.getRatings().stream().mapToInt(Rating::getValue).average().orElse(0.0)
                );
                case "comment_number" -> Comparator.comparingInt(p -> p.getComments().size());
                case "rating_number" -> Comparator.comparingInt(p -> p.getRatings().size());
                default -> Comparator.comparing(Publication::getCreatedAt);
            };

            if (!asc) comparator = comparator.reversed();
            publications = publications.stream().sorted(comparator).toList();
        }

        return paginate(publications, page, pageSize);
    }

    private List<Publication> paginate(List<Publication> publications, Integer page, Integer pageSize) {
        if (page == null || pageSize == null || pageSize <= 0) {
            return publications;
        }
        int safePage = Math.max(page, 1);
        int fromIndex = Math.max(0, (safePage - 1) * pageSize);
        if (fromIndex >= publications.size()) {
            return List.of();
        }
        int toIndex = Math.min(fromIndex + pageSize, publications.size());
        return new ArrayList<>(publications).subList(fromIndex, toIndex);
    }

    public List<Publication> findByTag(String tagName) {
        if (tagName == null || tagName.isBlank()) {
            return Collections.emptyList();
        }

        return em.createQuery(
                        "SELECT DISTINCT p FROM Publication p " +
                                "JOIN FETCH p.tags t " +
                                "LEFT JOIN FETCH p.comments " +
                                "LEFT JOIN FETCH p.ratings " +
                                "WHERE LOWER(t.name) LIKE LOWER(:tagName) " +
                                "AND p.visible = TRUE AND p.deletedAt IS NULL " +
                                "ORDER BY p.createdAt DESC",
                        Publication.class)
                .setParameter("tagName", "%" + tagName.trim() + "%")
                .getResultList();
    }

    public List<Publication> findByScientificArea(String scientificArea) {
        if (scientificArea == null || scientificArea.isBlank()) {
            return Collections.emptyList();
        }

        return em.createQuery(
                        "SELECT DISTINCT p FROM Publication p " +
                                "LEFT JOIN FETCH p.tags " +
                                "LEFT JOIN FETCH p.comments " +
                                "LEFT JOIN FETCH p.ratings " +
                                "WHERE LOWER(p.scientificArea) LIKE LOWER(:scientificArea) " +
                                "AND p.visible = TRUE AND p.deletedAt IS NULL " +
                                "ORDER BY p.createdAt DESC",
                        Publication.class)
                .setParameter("scientificArea", "%" + scientificArea.trim() + "%")
                .getResultList();
    }

    public List<Comment> findCommentsByPublicationId(Long publicationId) {
        return findCommentsByPublicationId(publicationId, false);
    }

    public List<Comment> findCommentsByPublicationId(Long publicationId, boolean includeHidden) {
        StringBuilder jpql = new StringBuilder(
                "SELECT DISTINCT c FROM Comment c " +
                        "JOIN FETCH c.author " +
                        "LEFT JOIN FETCH c.likedBy " +
                        "WHERE c.publication.id = :publicationId " +
                        "AND c.deletedAt IS NULL "
        );

        if (!includeHidden) {
            jpql.append("AND c.visible = true ");
        }

        jpql.append("ORDER BY c.createdAt DESC");

        return em.createQuery(jpql.toString(), Comment.class)
                .setParameter("publicationId", publicationId)
                .getResultList();
    }

    private String saveFile(InputStream fileInputStream, String originalFileName) throws IOException {
        String basePath = System.getenv("PUBLICATION_DATA_PATH");
        if (basePath == null || basePath.isBlank()) {
            String jbossDataDir = System.getProperty("jboss.server.data.dir");
            if (jbossDataDir != null && !jbossDataDir.isBlank()) {
                basePath = Paths.get(jbossDataDir, "publications").toString();
            } else {
                basePath = Paths.get(
                        System.getProperty("java.io.tmpdir", "/tmp"),
                        "dae_publications"
                ).toString();
            }
        }

        Path baseDir = Paths.get(basePath);
        if (!Files.exists(baseDir)) Files.createDirectories(baseDir);

        if (!Files.isWritable(baseDir)) {
            Path fallbackDir = Paths.get(
                    System.getProperty("java.io.tmpdir", "/tmp"),
                    "dae_publications"
            );
            if (!baseDir.equals(fallbackDir)) {
                Files.createDirectories(fallbackDir);
                if (Files.isWritable(fallbackDir)) {
                    logger.warning("Publication storage path not writable: " + baseDir + ". Falling back to " + fallbackDir);
                    baseDir = fallbackDir;
                } else {
                    throw new IOException("Publication storage directory not writable: " + baseDir);
                }
            } else {
                throw new IOException("Publication storage directory not writable: " + baseDir);
            }
        }

        String safeFileName = originalFileName.replaceAll("[^a-zA-Z0-9\\.\\-_]", "_");
        String uniqueName = System.currentTimeMillis() + "_" + safeFileName;
        Path filePath = baseDir.resolve(uniqueName);

        Files.copy(fileInputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
        return filePath.toAbsolutePath().toString();
    }

    @Transactional
    public void addRating(Long publicationId, User user, int value) {
        if (value < 1 || value > 5)
            throw new IllegalArgumentException("Rating must be between 1 and 5.");

        Publication publication = em.find(Publication.class, publicationId);
        if (publication == null)
            throw new EntityNotFoundException("Publication not found.");

        boolean alreadyRated = publication.getRatings().stream()
                .anyMatch(r -> r.getUser().equals(user));
        if (alreadyRated)
            throw new IllegalArgumentException("User has already rated this publication.");

        Rating rating = new Rating(user, publication, value);
        em.persist(rating);
        publication.getRatings().add(rating);
        publication.setUpdatedAt(LocalDateTime.now());
        em.merge(publication);
    }

    @Transactional
    public void addComment(Long publicationId, User user, String content) {
        if (content == null || content.isBlank())
            throw new IllegalArgumentException("Comment cannot be empty.");

        Publication publication = em.find(Publication.class, publicationId);
        if (publication == null)
            throw new EntityNotFoundException("Publication not found.");

        Comment comment = commentBean.create(user, publication, content, CommentTypeEnum.NEUTRAL);
        publication.getComments().add(comment);
        publication.setUpdatedAt(LocalDateTime.now());
        em.merge(publication);
    }

    @Transactional
    public void addTagsToPublication(Long publicationId, Set<String> tagNames, String username) {
        if (publicationId == null) throw new IllegalArgumentException("Publication ID is required.");
        if (tagNames == null || tagNames.isEmpty()) throw new IllegalArgumentException("At least one tag name is required.");

        Publication pub = find(publicationId);
        if (pub == null) throw new EntityNotFoundException("Publication not found.");
        User user = userBean.findByUsername(username);
        if (user == null) throw new EntityNotFoundException("User not found.");

        Set<String> oldTags = pub.getTags() == null
                ? Set.of()
                : pub.getTags().stream().map(Tag::getName).collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> normalized = tagNames.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (normalized.isEmpty()) throw new IllegalArgumentException("No valid tag names provided.");

        Set<Tag> toAssign = tagBean.findOrCreateTags(normalized);

        toAssign = toAssign.stream()
                .filter(t -> t.getDeletedAt() == null)
                .collect(Collectors.toSet());

        Set<String> alreadyAssigned = toAssign.stream()
                .filter(pub.getTags()::contains)
                .map(Tag::getName)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        if (!alreadyAssigned.isEmpty()) {
            throw new IllegalStateException("Tags already assigned: " + alreadyAssigned);
        }

        pub.getTags().addAll(toAssign);
        pub.setUpdatedAt(java.time.LocalDateTime.now());

        try {
            em.merge(pub);
            notificationBean.notifyTagSubscribers(pub);
            Set<String> newTags = pub.getTags().stream()
                    .map(Tag::getName)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            Map<String, Object[]> changes = new LinkedHashMap<>();
            changes.put("tags", new Object[]{oldTags.toString(), newTags.toString()});
            changeLogBean.create(pub, user, buildFieldsJson(changes), "Tags associadas à publicação.", "UPDATE");
            openProcessIfRejectedAndNotActive(pub, user);
        } catch (jakarta.persistence.PersistenceException e) {
            throw new IllegalStateException("Error adding tags to publication: " + e.getMessage(), e);
        }
    }

    @Transactional
    public void removeTagFromPublication(Long publicationId, Long tagId, String username) {
        if (publicationId == null) throw new IllegalArgumentException("Publication ID is required.");
        if (tagId == null) throw new IllegalArgumentException("Tag ID is required.");

        Publication pub = find(publicationId);
        if (pub == null) throw new EntityNotFoundException("Publication not found.");
        User user = userBean.findByUsername(username);
        if (user == null) throw new EntityNotFoundException("User not found.");

        Tag tag = em.find(Tag.class, tagId);
        if (tag == null) throw new EntityNotFoundException("Tag not found.");

        // verifica se a tag não está associada
        if (!tag.getPublications().contains(pub)) {
            throw new IllegalStateException("Tag is not associated with the specified publication.");
        }

        if (!pub.getTags().contains(tag)) {
            return;
        }

        Set<String> oldTags = pub.getTags() == null
                ? Set.of()
                : pub.getTags().stream().map(Tag::getName).collect(Collectors.toCollection(LinkedHashSet::new));
        pub.getTags().remove(tag);
        pub.setUpdatedAt(java.time.LocalDateTime.now());

        try {
            em.merge(pub);
            Set<String> newTags = pub.getTags().stream()
                    .map(Tag::getName)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            Map<String, Object[]> changes = new LinkedHashMap<>();
            changes.put("tags", new Object[]{oldTags.toString(), newTags.toString()});
            changeLogBean.create(pub, user, buildFieldsJson(changes), "Tag removida da publicação.", "UPDATE");
            openProcessIfRejectedAndNotActive(pub, user);
        } catch (jakarta.persistence.PersistenceException e) {
            throw new IllegalStateException("Error removing tag from publication: " + e.getMessage(), e);
        }
    }

    private void openProcessIfRejectedAndNotActive(Publication publication, User user) {
        if (publication == null || user == null) return;
        if (publication.getStatus() == PublicationStatus.ACTIVE) return;

        PublicationProcess latest = processBean.findLatestForPublication(publication.getId());
        if (latest != null && latest.getStatus() == ProcessStatus.REJECTED) {
            processBean.createAutomaticProcessForUpdate(publication, user);
        }
    }
}
