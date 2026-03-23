package pt.ipleiria.estg.ei.dae.project.dtos.http;

import java.io.Serializable;

public class ErrorResponseDTO implements Serializable {
    private String error;

    public ErrorResponseDTO() {}

    public ErrorResponseDTO(String error) {
        this.error = error;
    }

    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
}
