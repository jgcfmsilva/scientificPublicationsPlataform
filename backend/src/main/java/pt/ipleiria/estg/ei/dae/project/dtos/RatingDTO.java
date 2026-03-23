package pt.ipleiria.estg.ei.dae.project.dtos;

import pt.ipleiria.estg.ei.dae.project.entities.Rating;
import java.io.Serializable;

public class RatingDTO implements Serializable {

    private Long id;
    private int value;
    private String username;
    private Long publicationId;

    public RatingDTO() {
    }

    public RatingDTO(Long id, int value, String username, Long publicationId) {
        this.id = id;
        this.value = value;
        this.username = username;
        this.publicationId = publicationId;
    }

    public static RatingDTO fromEntity(Rating rating) {
        if (rating == null) return null;

        return new RatingDTO(
                rating.getId(),
                rating.getValue(),
                rating.getUser() != null ? rating.getUser().getUsername() : null,
                rating.getPublication() != null ? rating.getPublication().getId() : null
        );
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

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public Long getPublicationId() {
        return publicationId;
    }

    public void setPublicationId(Long publicationId) {
        this.publicationId = publicationId;
    }
}