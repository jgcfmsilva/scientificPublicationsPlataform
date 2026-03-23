package pt.ipleiria.estg.ei.dae.project.dtos;

import pt.ipleiria.estg.ei.dae.project.entities.Comment;
import pt.ipleiria.estg.ei.dae.project.enums.CommentTypeEnum;

import java.io.Serializable;
import java.time.LocalDateTime;

public class CommentDTO implements Serializable {

    private Long id;
    private String content;
    private CommentTypeEnum type;
    private boolean visible;
    private LocalDateTime createdAt;
    private String authorUsername;
    private String authorName;
    private Long publicationId;
    private int likeCount;

    public CommentDTO() {}

    public CommentDTO(Comment comment) {
        this.id = comment.getId();
        this.content = comment.getContent();
        this.type = comment.getType();
        this.visible = comment.isVisible();
        this.createdAt = comment.getCreatedAt();

        if (comment.getAuthor() != null) {
            this.authorUsername = comment.getAuthor().getUsername();
            this.authorName = comment.getAuthor().getName();
        }

        if (comment.getPublication() != null) {
            this.publicationId = comment.getPublication().getId();
        }

        this.likeCount = comment.getLikeCount();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public CommentTypeEnum getType() { return type; }
    public void setType(CommentTypeEnum type) { this.type = type; }

    public boolean isVisible() { return visible; }
    public void setVisible(boolean visible) { this.visible = visible; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getAuthorUsername() { return authorUsername; }
    public void setAuthorUsername(String authorUsername) { this.authorUsername = authorUsername; }

    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }

    public Long getPublicationId() { return publicationId; }
    public void setPublicationId(Long publicationId) { this.publicationId = publicationId; }

    public int getLikeCount() { return likeCount; }
    public void setLikeCount(int likeCount) { this.likeCount = likeCount; }
}
