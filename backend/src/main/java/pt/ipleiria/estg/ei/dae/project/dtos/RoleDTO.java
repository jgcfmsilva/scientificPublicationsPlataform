package pt.ipleiria.estg.ei.dae.project.dtos;

import pt.ipleiria.estg.ei.dae.project.entities.Role;
import java.util.List;
import java.util.stream.Collectors;

public class RoleDTO {
    private String name;
    private String label;
    private List<String> features;

    public static RoleDTO fromEntity(Role role) {
        RoleDTO dto = new RoleDTO();
        dto.name = role.getName();
        dto.label = role.getLabel();
        dto.features = role.getFeatures().stream()
                .map(f -> f.getName())
                .collect(Collectors.toList());
        return dto;
    }

    public String getName() { return name; }
    public String getLabel() { return label; }
    public List<String> getFeatures() { return features; }

    public void setName(String name) { this.name = name; }
    public void setLabel(String label) { this.label = label; }
    public void setFeatures(List<String> features) { this.features = features; }
}