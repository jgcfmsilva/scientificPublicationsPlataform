package pt.ipleiria.estg.ei.dae.project.dtos;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

import pt.ipleiria.estg.ei.dae.project.enums.PublicationStatus;

public class PublicationUpdateRequestDTO {
    private String title;
    private String abstractText;
    @JsonProperty("contentText")
    @JsonAlias({ "content_text" })
    private String contentText;
    private String scientificArea;
    private List<String> tags;

    private Boolean visible;
    private Boolean showComments;
    private Boolean showTags;
    private Boolean archived;
    private PublicationStatus status;
    private Boolean submit;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAbstractText() { return abstractText; }
    public void setAbstractText(String abstractText) { this.abstractText = abstractText; }

    public String getContentText() { return contentText; }
    public void setContentText(String contentText) { this.contentText = contentText; }

    public String getScientificArea() { return scientificArea; }
    public void setScientificArea(String scientificArea) { this.scientificArea = scientificArea; }

    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; }

    public Boolean getVisible() { return visible; }
    public void setVisible(Boolean visible) { this.visible = visible; }

    public Boolean getShowComments() { return showComments; }
    public void setShowComments(Boolean showComments) { this.showComments = showComments; }

    public Boolean getShowTags() { return showTags; }
    public void setShowTags(Boolean showTags) { this.showTags = showTags; }

    public Boolean getArchived() { return archived; }
    public void setArchived(Boolean archived) { this.archived = archived; }

    public PublicationStatus getStatus() { return status; }
    public void setStatus(PublicationStatus status) { this.status = status; }

    public Boolean getSubmit() { return submit; }
    public void setSubmit(Boolean submit) { this.submit = submit; }
}
