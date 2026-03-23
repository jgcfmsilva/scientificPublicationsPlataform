package pt.ipleiria.estg.ei.dae.project.dtos;

import pt.ipleiria.estg.ei.dae.project.entities.UserActivity;

import java.time.LocalDateTime;
import java.util.Map;

public class UserActivityDTO {
    private Long id;
    private String username;
    private String avatarUrl;
    private String action;
    private String entity;
    private String entityId;
    private LocalDateTime createdAt;
    private Map<String, Object> metadata;

    public UserActivityDTO() {}

    public UserActivityDTO(
            Long id,
            String username,
            String avatarUrl,
            String action,
            String entity,
            String entityId,
            LocalDateTime createdAt,
            Map<String, Object> metadata
    ) {
        this.id = id;
        this.username = username;
        this.avatarUrl = avatarUrl;
        this.action = action;
        this.entity = entity;
        this.entityId = entityId;
        this.createdAt = createdAt;
        this.metadata = metadata;
    }

    public static UserActivityDTO fromEntity(UserActivity activity) {
        if (activity == null) {
            return null;
        }
        String description = activity.getDescription();
        String action = description != null ? description : "Atividade";
        String entity = deriveEntityFromDescription(description);
        String avatarUrl = activity.getUser() != null ? activity.getUser().getAvatarUrl() : null;

        return new UserActivityDTO(
                activity.getId(),
                activity.getUser() != null ? activity.getUser().getUsername() : null,
                avatarUrl,
                action,
                entity,
                null,
                activity.getActionDate(),
                null
        );
    }

    private static String deriveEntityFromDescription(String description) {
        if (description == null) {
            return "Atividade";
        }
        String lower = description.toLowerCase();
        if (lower.contains("login") || lower.contains("sessao") || lower.contains("password")) {
            return "Autenticacao";
        }
        if (lower.contains("coment")) {
            return "Comentario";
        }
        if (lower.contains("publica")) {
            return "Publicacao";
        }
        if (lower.contains("avali") || lower.contains("rating")) {
            return "Rating";
        }
        if (lower.contains("tag")) {
            return "Tag";
        }
        if (lower.contains("process")) {
            return "Processo";
        }
        if (lower.contains("utilizador")) {
            return "Utilizador";
        }
        return "Atividade";
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getAvatarUrl() { return avatarUrl; }
    public String getAction() { return action; }
    public String getEntity() { return entity; }
    public String getEntityId() { return entityId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Map<String, Object> getMetadata() { return metadata; }

    public void setId(Long id) { this.id = id; }
    public void setUsername(String username) { this.username = username; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public void setAction(String action) { this.action = action; }
    public void setEntity(String entity) { this.entity = entity; }
    public void setEntityId(String entityId) { this.entityId = entityId; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }
}
