package pt.ipleiria.estg.ei.dae.project.entities;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;
import pt.ipleiria.estg.ei.dae.project.enums.ProcessStatus;

@Entity
@Table(name = "publication_processes")
@NamedQueries({
    @NamedQuery(name = "PublicationProcess.findByPublicationId",
                query = "SELECT DISTINCT p FROM PublicationProcess p " +
                        "LEFT JOIN FETCH p.createdBy " +
                        "LEFT JOIN FETCH p.resolvedBy " +
                        "LEFT JOIN FETCH p.changeLog " +
                        "LEFT JOIN FETCH p.publication " +
                        "WHERE p.publication.id = :id " +
                        "ORDER BY p.createdAt DESC")
})
public class PublicationProcess implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "publication_id")
    private Publication publication;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProcessStatus status = ProcessStatus.PENDING;

    @Column(length = 2000)
    private String reason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by")
    private User resolvedBy;

    private LocalDateTime resolvedAt;

    @Column(length = 2000)
    private String comments;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "change_log_id")
    private ChangeLog changeLog;

    public PublicationProcess() {}

    public PublicationProcess(Publication publication, User createdBy, String reason, String comments) {
        this.publication = publication;
        this.createdBy = createdBy;
        this.reason = reason;
        this.comments = comments;
        this.status = ProcessStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }

    public Publication getPublication() { return publication; }
    public void setPublication(Publication publication) { this.publication = publication; }

    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public ProcessStatus getStatus() { return status; }
    public void setStatus(ProcessStatus status) { this.status = status; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public User getResolvedBy() { return resolvedBy; }
    public void setResolvedBy(User resolvedBy) { this.resolvedBy = resolvedBy; }

    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }

    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }

    public ChangeLog getChangeLog() { return changeLog; }
    public void setChangeLog(ChangeLog changeLog) { this.changeLog = changeLog; }
}
