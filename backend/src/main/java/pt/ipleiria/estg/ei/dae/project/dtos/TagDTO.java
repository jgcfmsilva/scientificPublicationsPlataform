package pt.ipleiria.estg.ei.dae.project.dtos;

import pt.ipleiria.estg.ei.dae.project.entities.Tag;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

public class TagDTO implements Serializable {

    private Long id;
    private String name;
    private String description;
    private Date createdAt;
    private Date updatedAt;
    private Date deletedAt;
    private Boolean visible;
    private List<String> subscribers;

    public TagDTO() {
    }

    public TagDTO(Long id, String name, String description, Date createdAt, Date updatedAt, Date deletedAt, Boolean visible, List<String> subscribers) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.deletedAt = deletedAt;
        this.visible = visible;
        this.subscribers = subscribers;
    }

    public TagDTO(Tag tag) {
        this.id = tag.getId();
        this.name = tag.getName();
        this.description = tag.getDescription();
        this.createdAt = tag.getCreatedAt();
        this.updatedAt = tag.getUpdatedAt();
        this.deletedAt = tag.getDeletedAt();
        this.visible = tag.isVisible();
        this.subscribers = tag.getSubscribers() != null
                ? tag.getSubscribers().stream().map(u -> u.getEmail()).collect(Collectors.toList())
                : List.of();
    }

    public static List<TagDTO> from(List<Tag> tags) {
        return tags.stream().map(TagDTO::new).toList();
    }

    public static TagDTO fromEntity(Tag tag) {
        if (tag == null) return null;

        List<String> subs = tag.getSubscribers() != null
                ? tag.getSubscribers().stream().map(u -> u.getEmail()).collect(Collectors.toList())
                : List.of();

        return new TagDTO(
                tag.getId(),
                tag.getName(),
                tag.getDescription(),
                tag.getCreatedAt(),
                tag.getUpdatedAt(),
                tag.getDeletedAt(),
                tag.isVisible(),
                subs
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Date getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(Date deletedAt) {
        this.deletedAt = deletedAt;
    }

    public Boolean getVisible() {
        return visible;
    }

    public void setVisible(Boolean visible) {
        this.visible = visible;
    }

    public List<String> getSubscribers() {
        return subscribers;
    }

    public void setSubscribers(List<String> subscribers) {
        this.subscribers = subscribers;
    }
}
