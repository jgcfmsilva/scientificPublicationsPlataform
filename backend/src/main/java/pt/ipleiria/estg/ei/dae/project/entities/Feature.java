package pt.ipleiria.estg.ei.dae.project.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;

@Entity
@Table(name = "features", uniqueConstraints = {
        @UniqueConstraint(columnNames = "name")
})
@NamedQueries({
        @NamedQuery(
                name = "Feature.getAll",
                query = "SELECT f FROM Feature f ORDER BY f.name"
        ),
        @NamedQuery(
                name = "Feature.getByName",
                query = "SELECT f FROM Feature f WHERE f.name = :name"
        )
})

public class Feature implements Serializable {

    @Id
    @NotBlank
    @Size(max = 50)
    @Column(unique = true, length = 50)
    private String name;

    @NotBlank
    @Size(max = 255)
    @Column(length = 255, nullable = false)
    private String description;

    public Feature() {
    }

    public Feature(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}