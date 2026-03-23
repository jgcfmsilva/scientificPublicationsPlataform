package pt.ipleiria.estg.ei.dae.project.dtos.http;

import java.io.Serializable;

public class SuccessResponseDTO implements Serializable {
    private String message;

    public SuccessResponseDTO() {}

    public SuccessResponseDTO(String message) {
        this.message = message;
    }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
