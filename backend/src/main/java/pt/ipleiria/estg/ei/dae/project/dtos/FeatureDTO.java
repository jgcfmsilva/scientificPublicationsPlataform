package pt.ipleiria.estg.ei.dae.project.dtos;

import pt.ipleiria.estg.ei.dae.project.entities.Feature;

public class FeatureDTO {
    private String name;
    private String description;

    public static FeatureDTO fromEntity(Feature f) {
        FeatureDTO dto = new FeatureDTO();
        dto.name = f.getName();
        dto.description = f.getDescription();
        return dto;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }

    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
}
