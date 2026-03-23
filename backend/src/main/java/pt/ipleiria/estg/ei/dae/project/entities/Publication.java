package pt.ipleiria.estg.ei.dae.project.entities;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonManagedReference;

import pt.ipleiria.estg.ei.dae.project.enums.PublicationStatus;

@Entity
@Table(name = "publications")
@NamedQueries({
    @NamedQuery(name = "Publication.findAllVisible",
            query = "SELECT p FROM Publication p WHERE p.visible = TRUE"),
    @NamedQuery(name = "Publication.findByAuthor",
            query = "SELECT p FROM Publication p WHERE LOWER(p.author) LIKE LOWER(:author)"),
    @NamedQuery(name = "Publication.findByTitle",
            query = "SELECT p FROM Publication p WHERE LOWER(p.title) LIKE LOWER(:title)")
})
public class Publication implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false)
    private String author;

    @Column(length = 4000)
    private String abstractText;

    @Lob
    @Column(name = "content_text", columnDefinition = "TEXT")
    private String contentText;

    @Column(name = "file_path")
    private String filePath;

    @Column(name = "file_type")
    private String fileType;

    @Column(name = "scientific_area", nullable = false, length = 255)
    private String scientificArea;

    @Column(nullable = false)
    private boolean visible = true;

    @Column(name = "show_comments", nullable = false)
    private boolean showComments = true;

    @Column(name = "show_tags", nullable = false)
    private boolean showTags = true;

    @Version
    @Column(name = "version")
    private Long version;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "publication_tags",
        joinColumns = @JoinColumn(name = "publication_id"),
        inverseJoinColumns = @JoinColumn(name = "tag_id")
    )
    private Set<Tag> tags = new HashSet<>();
    

    @OneToMany(mappedBy = "publication", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonManagedReference
    private Set<Comment> comments = new HashSet<>();

    @OneToMany(mappedBy = "publication", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<Rating> ratings = new HashSet<>();

    @OneToMany(mappedBy = "publication", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<PublicationProcess> processes = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PublicationStatus status = PublicationStatus.PENDING_AUTHOR;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private User createdBy;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = true)
    private LocalDateTime updatedAt;

    @PreUpdate
    private void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    @PrePersist
    private void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    public Publication() {}

    public Publication(String title, String author, String filePath, String fileType, String scientificArea, User createdBy) {
        this.title = title;
        this.author = author;
        this.filePath = filePath;
        this.fileType = fileType;
        this.createdBy = createdBy;
        this.visible = false;
        this.createdAt = LocalDateTime.now();
        this.status = PublicationStatus.PENDING_AUTHOR;
        this.scientificArea = scientificArea;
    }

    public Publication(String title, String author, String contentText, String scientificArea, User createdBy) {
        this.title = title;
        this.author = author;
        this.contentText = contentText;
        this.createdBy = createdBy;
        this.visible = false;
        this.createdAt = LocalDateTime.now();
        this.status = PublicationStatus.PENDING_AUTHOR;
        this.scientificArea = scientificArea;
    }

    public Long getId() { return id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }

    public String getAbstractText() { return abstractText; }
    public void setAbstractText(String abstractText) { this.abstractText = abstractText; }

    public String getContentText() { return contentText; }
    public void setContentText(String contentText) { this.contentText = contentText; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }

    public boolean isVisible() { return visible; }
    public void setVisible(boolean visible) { this.visible = visible; }

    public boolean isShowComments() { return showComments; }
    public void setShowComments(boolean showComments) { this.showComments = showComments; }

    public boolean isShowTags() { return showTags; }
    public void setShowTags(boolean showTags) { this.showTags = showTags; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }

    public Set<Tag> getTags() { return tags; }
    public void setTags(Set<Tag> tags) { this.tags = tags; }

    public Set<Comment> getComments() { return comments; }
    public void setComments(Set<Comment> comments) { this.comments = comments; }
    
    public Set<Rating> getRatings() { return ratings; }
    public void setRatings(Set<Rating> ratings) { this.ratings = ratings; }

    public Set<PublicationProcess> getProcesses() { return processes; }
    public void setProcesses(Set<PublicationProcess> processes) { this.processes = processes; }

    public PublicationStatus getStatus() { return status; }
    public void setStatus(PublicationStatus status) { this.status = status; }

    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }

    public String getScientificArea() { return scientificArea; }
    public void setScientificArea(String scientificArea) { this.scientificArea = scientificArea; }
}
