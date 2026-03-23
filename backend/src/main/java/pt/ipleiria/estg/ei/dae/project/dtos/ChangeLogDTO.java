package pt.ipleiria.estg.ei.dae.project.dtos;

import pt.ipleiria.estg.ei.dae.project.entities.ChangeLog;

import java.io.Serializable;
import java.time.LocalDateTime;

public class ChangeLogDTO implements Serializable {

    private Long id;
    private Long publicationId;

    private String changedByUsername;
    private String changedByName;

    private String fieldsJson;
    private String description;
    private String action;
    private LocalDateTime changedAt;

    public ChangeLogDTO() {}

    public ChangeLogDTO(ChangeLog log) {
        if (log == null) return;

        this.id = log.getId();
        this.publicationId = (log.getPublication() != null) ? log.getPublication().getId() : null;

        this.changedByUsername = (log.getChangedBy() != null) ? log.getChangedBy().getUsername() : null;
        this.changedByName = (log.getChangedBy() != null) ? log.getChangedBy().getName() : null;

        this.fieldsJson = log.getFieldsJson();
        this.description = log.getDescription();
        this.action = log.getAction();
        this.changedAt = log.getChangedAt();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getPublicationId() { return publicationId; }
    public void setPublicationId(Long publicationId) { this.publicationId = publicationId; }

    public String getChangedByUsername() { return changedByUsername; }
    public void setChangedByUsername(String changedByUsername) { this.changedByUsername = changedByUsername; }

    public String getChangedByName() { return changedByName; }
    public void setChangedByName(String changedByName) { this.changedByName = changedByName; }

    public String getFieldsJson() { return fieldsJson; }
    public void setFieldsJson(String fieldsJson) { this.fieldsJson = fieldsJson; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public LocalDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }
}
