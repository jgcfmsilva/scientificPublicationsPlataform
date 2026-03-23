package pt.ipleiria.estg.ei.dae.project.entities;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
@Table(name = "change_logs")
@NamedQueries({
    @NamedQuery(
        name = "ChangeLog.findByPublication",
        query = "SELECT c FROM ChangeLog c WHERE c.publication.id = :publicationId ORDER BY c.changedAt DESC"
    ),
    @NamedQuery(
        name = "ChangeLog.findByUser",
        query = "SELECT c FROM ChangeLog c WHERE c.changedBy.username = :username ORDER BY c.changedAt DESC"
    )
})
public class ChangeLog implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "publication_id")
    private Publication publication;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private User changedBy;

    @Lob
    @Column(name = "fields_json", columnDefinition = "TEXT")
    private String fieldsJson; // stores JSON array: [{field, oldValue, newValue}, ...]

    @Column(length = 1000)
    private String description; // free-form description of the change

    @Column(nullable = false, length = 50)
    private String action; // CREATE, UPDATE, DELETE

    @Column(nullable = false, updatable = false)
    private LocalDateTime changedAt = LocalDateTime.now();

    public ChangeLog() {}

    public ChangeLog(Publication publication, User changedBy, String fieldsJson, String description, String action) {
        this.publication = publication;
        this.changedBy = changedBy;
        this.fieldsJson = (fieldsJson == null || fieldsJson.isBlank()) ? "[]" : fieldsJson;
        this.description = description;
        this.action = action;
    }

    public Long getId() { return id; }

    public Publication getPublication() { return publication; }
    public void setPublication(Publication publication) { this.publication = publication; }

    public User getChangedBy() { return changedBy; }
    public void setChangedBy(User changedBy) { this.changedBy = changedBy; }

    public String getFieldsJson() { return fieldsJson; }
    public void setFieldsJson(String fieldsJson) {
        this.fieldsJson = (fieldsJson == null || fieldsJson.isBlank()) ? "[]" : fieldsJson;
    }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public LocalDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }
}
