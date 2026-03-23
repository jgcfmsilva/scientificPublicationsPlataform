package pt.ipleiria.estg.ei.dae.project.entities;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Date;

@Entity
@Table(
    name = "ratings",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "publication_id"})
)
@NamedQueries({
    @NamedQuery(
        name = "Rating.getAverageByPublication",
        query = "SELECT AVG(r.value) FROM Rating r WHERE r.publication.id = :pubId"
    ),
    @NamedQuery(
        name = "Rating.findByUserAndPublication",
        query = "SELECT r FROM Rating r WHERE r.user.id = :userId AND r.publication.id = :pubId"
    )
})
public class Rating implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private int value;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "publication_id")
    private Publication publication;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(nullable = false)
    private Date createdAt = new Date();

    public Rating() {
    }

    public Rating(User user, Publication publication, int value) {
        this.user = user;
        this.publication = publication;
        this.value = value;
        this.createdAt = new Date();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public int getValue() {
        return value;
    }

    public void setValue(int value) {
        this.value = value;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Publication getPublication() {
        return publication;
    }

    public void setPublication(Publication publication) {
        this.publication = publication;
    }

    public Date getCreatedAt() { 
        return createdAt; 
    }

    public void setCreatedAt(Date createdAt) { 
        this.createdAt = createdAt; 
    }
}