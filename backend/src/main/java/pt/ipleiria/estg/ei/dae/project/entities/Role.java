package pt.ipleiria.estg.ei.dae.project.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "roles", uniqueConstraints = {
        @UniqueConstraint(columnNames = "name")
})
@NamedQueries({
        @NamedQuery(
                name = "Role.getAll",
                query = "SELECT r FROM Role r ORDER BY r.label"
        ),
        @NamedQuery(
                name = "Role.getByName",
                query = "SELECT r FROM Role r WHERE r.name = :name"
        )
})

public class Role implements Serializable {

    @Id
    @Column(name = "name", unique = true, nullable = false, length = 50)
    private String name;

    @NotBlank
    @Column(nullable = false, length = 50)
    private String label;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "role_features",
            joinColumns = @JoinColumn(name = "role_name", referencedColumnName = "name"),
            inverseJoinColumns = @JoinColumn(name = "feature_name", referencedColumnName = "name")
    )
    private Set<Feature> features = new HashSet<>();

    @OneToMany(mappedBy = "role", fetch = FetchType.LAZY)
    private Set<User> users = new HashSet<>();

    public Role() {}

    public Role(String name, String label) {
        this.name = name;
        this.label = label;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public Set<Feature> getFeatures() { return features; }
    public void setFeatures(Set<Feature> features) { this.features = features; }

    public Set<User> getUsers() { return users; }
    public void setUsers(Set<User> users) { this.users = users; }

    public void addFeature(Feature feature) {
        this.features.add(feature);
    }
    public void removeFeature(Feature feature) {
        this.features.remove(feature);
    }
}