package pt.ipleiria.estg.ei.dae.project.dtos;

import pt.ipleiria.estg.ei.dae.project.entities.Publication;
import pt.ipleiria.estg.ei.dae.project.entities.Rating;
import pt.ipleiria.estg.ei.dae.project.entities.Tag;
import pt.ipleiria.estg.ei.dae.project.enums.PublicationStatus;
import pt.ipleiria.estg.ei.dae.project.enums.RoleEnum;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class PublicationDTO {

    private Long id;
    private String title;
    private String author;
    private String abstractText;
    private String contentText;
    private String filePath;
    private String fileType;
    private boolean visible;
    private boolean showComments;
    private boolean showTags;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private List<String> tags;
    private List<CommentDTO> comments;
    private int commentCount;
    private double averageRating;
    private int ratingCount;
    private PublicationStatus status;
    private LocalDateTime deletedAt;   
    private String scientificArea;

    public PublicationDTO() {}

    public PublicationDTO(Publication publication, double avgRating, RoleEnum role) {
        this.id = publication.getId();
        this.title = publication.getTitle();
        this.author = publication.getAuthor();
        this.abstractText = publication.getAbstractText();
        this.contentText = publication.getContentText();
        this.filePath = publication.getFilePath() != null
                ? "/publications/" + publication.getId() + "/file"
                : null;
        this.fileType = publication.getFileType();
        this.visible = publication.isVisible();
        this.showComments = publication.isShowComments();
        this.showTags = publication.isShowTags();
        this.createdAt = publication.getCreatedAt();
        this.updatedAt = publication.getUpdatedAt();
        this.createdBy = publication.getCreatedBy() != null ? publication.getCreatedBy().getUsername() : null;

        boolean canSeeAll = (role == RoleEnum.ADMIN || role == RoleEnum.RESPONSAVEL);

        if ((publication.isShowTags() || canSeeAll) && publication.getTags() != null) {
            this.tags = publication.getTags()
                    .stream()
                    .map(Tag::getName)
                    .collect(Collectors.toList());
        }

        if ((publication.isShowComments() || canSeeAll) && publication.getComments() != null) {
            this.comments = publication.getComments()
                    .stream()
                    .filter(c -> c.isVisible() || canSeeAll)
                    .map(CommentDTO::new)
                    .collect(Collectors.toList());
        }
        this.commentCount = this.comments != null ? this.comments.size() : 0;

        double rawAverage = publication.getRatings().stream()
                .mapToInt(Rating::getValue)
                .average()
                .orElse(0.0);
        this.averageRating = roundToTwoDecimals(rawAverage);
        this.ratingCount = publication.getRatings() != null ? publication.getRatings().size() : 0;

        this.status = publication.getStatus();
        this.deletedAt = publication.getDeletedAt();
        this.scientificArea = publication.getScientificArea();
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getAbstractText() { return abstractText; }
    public String getContentText() { return contentText; }
    public String getFilePath() { return filePath; }
    public String getFileType() { return fileType; }
    public boolean isVisible() { return visible; }
    public boolean isShowComments() { return showComments; }
    public boolean isShowTags() { return showTags; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public String getCreatedBy() { return createdBy; }
    public List<String> getTags() { return tags; }
    public int getCommentCount() { return commentCount; }
    public double getAverageRating() { return averageRating; }
    public int getRatingCount() { return ratingCount; }
    public PublicationStatus getStatus() { return status; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public String getScientificArea() { return scientificArea; }
    public void setStatus(PublicationStatus status) { this.status = status; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
    public void setScientificArea(String scientificArea) { this.scientificArea = scientificArea; }
    public void setTitle(String title) { this.title = title; }
    public void setAbstractText(String abstractText) { this.abstractText = abstractText; }
    public void setContentText(String contentText) { this.contentText = contentText; }
    public void setTags(List<String> tags) { this.tags = tags; }

    private static double roundToTwoDecimals(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
