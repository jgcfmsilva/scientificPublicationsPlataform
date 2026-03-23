package pt.ipleiria.estg.ei.dae.project.dtos;

import pt.ipleiria.estg.ei.dae.project.entities.PublicationProcess;
import java.time.LocalDateTime;

public class PublicationProcessDTO {
    private Long id;
    private String publicationTitle;
    private Long publicationId;
    private String createdBy;
    private LocalDateTime createdAt;
    private String status;
    private String reason;
    private String resolvedBy;
    private LocalDateTime resolvedAt;
    private String comments;
    private ChangeLogDTO changeLog;

    public PublicationProcessDTO() {}

    public static PublicationProcessDTO fromEntity(PublicationProcess p) {
        PublicationProcessDTO dto = new PublicationProcessDTO();
        dto.id = p.getId();
        dto.publicationId = p.getPublication() != null ? p.getPublication().getId() : null;
        dto.publicationTitle = p.getPublication() != null ? p.getPublication().getTitle() : null;
        dto.createdBy = p.getCreatedBy() != null ? p.getCreatedBy().getUsername() : null;
        dto.createdAt = p.getCreatedAt();
        dto.status = p.getStatus() != null ? p.getStatus().getValue() : null;
        dto.reason = p.getReason();
        dto.resolvedBy = p.getResolvedBy() != null ? p.getResolvedBy().getUsername() : null;
        dto.resolvedAt = p.getResolvedAt();
        dto.comments = p.getComments();
        dto.changeLog = p.getChangeLog() != null ? new ChangeLogDTO(p.getChangeLog()) : null;
        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPublicationTitle() { return publicationTitle; }
    public void setPublicationTitle(String publicationTitle) { this.publicationTitle = publicationTitle; }

    public Long getPublicationId() { return publicationId; }
    public void setPublicationId(Long publicationId) { this.publicationId = publicationId; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getResolvedBy() { return resolvedBy; }
    public void setResolvedBy(String resolvedBy) { this.resolvedBy = resolvedBy; }

    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }

    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }

    public ChangeLogDTO getChangeLog() { return changeLog; }
    public void setChangeLog(ChangeLogDTO changeLog) { this.changeLog = changeLog; }
}
