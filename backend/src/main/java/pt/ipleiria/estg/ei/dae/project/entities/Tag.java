package pt.ipleiria.estg.ei.dae.project.entities;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.*;

@Entity
@Table(name = "tags")
@NamedQueries({
    @NamedQuery(name = "Tag.getAll", query = "SELECT t FROM Tag t ORDER BY t.name"),
    @NamedQuery(name = "Tag.findByName", query = "SELECT t FROM Tag t WHERE LOWER(t.name) = LOWER(:name)")
})
public class Tag implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(length = 255)
    private String description;

    @Column(nullable = false)
    private boolean visible = true;

    @Temporal(TemporalType.TIMESTAMP)
    private Date createdAt = new Date();

    @Temporal(TemporalType.TIMESTAMP)
    private Date updatedAt = new Date();

    @PreUpdate
    private void onUpdate() {
        updatedAt = new Date();
    }

    @PrePersist
    private void onCreate() {
        createdAt = new Date();
        updatedAt = new Date();
    }

    @Temporal(TemporalType.TIMESTAMP)
    private Date deletedAt;

    @ManyToMany(mappedBy = "tags")
    private Set<Publication> publications = new HashSet<>();

    @ManyToMany
    @JoinTable(
            name = "tag_subscriptions",
            joinColumns = @JoinColumn(name = "tag_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id")
    )
    private Set<User> subscribers = new HashSet<>();

    public Tag() {}

    public Tag(String name, String description) {
        this.name = name;
        this.description = description;
        this.createdAt = new Date();
        this.visible = true;
    }

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }

    public void setDescription(String description) { this.description = description; }

    public boolean isVisible() { return visible; }

    public void setVisible(boolean visible) { this.visible = visible; }

    public Date getCreatedAt() { return createdAt; }

    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }

    public Date getUpdatedAt() { return updatedAt; }

    public void setUpdatedAt(Date updatedAt) { this.updatedAt = updatedAt; }

    public Date getDeletedAt() { return deletedAt; }

    public void setDeletedAt(Date deletedAt) { this.deletedAt = deletedAt; }

    public Set<Publication> getPublications() { return publications; }

    public void setPublications(Set<Publication> publications) { this.publications = publications; }

    public Set<User> getSubscribers() { return subscribers; }

    public void setSubscribers(Set<User> subscribers) { this.subscribers = subscribers; }

    public void addSubscriber(User user) {
        subscribers.add(user);
    }

    public void removeSubscriber(User user) {
        subscribers.remove(user);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Tag)) return false;
        Tag tag = (Tag) o;
        return Objects.equals(name.toLowerCase(), tag.name.toLowerCase());
    }

    @Override
    public int hashCode() {
        return Objects.hash(name.toLowerCase());
    }
}