package pt.ipleiria.estg.ei.dae.project.dtos;

public class VisibilityDTO {
    private boolean visible;

    public VisibilityDTO() {}

    public VisibilityDTO(boolean visible) {
        this.visible = visible;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }
}
