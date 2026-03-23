package pt.ipleiria.estg.ei.dae.project.ws;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import pt.ipleiria.estg.ei.dae.project.dtos.http.ErrorResponseDTO;
import pt.ipleiria.estg.ei.dae.project.ejbs.ScientificAreaBean;

@Path("/scientific-areas")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Scientific Areas", description = "Operations related to scientific areas")
@ApiResponses({
    @ApiResponse(responseCode = "500", description = "Internal server error",
        content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
    @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT token",
        content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
public class ScientificAreaService {

    @Inject
    private ScientificAreaBean scientificAreaBean;

    @GET
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "List scientific areas",
        description = "Returns all scientific areas available in the system.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Scientific areas retrieved successfully",
                content = @Content(array = @ArraySchema(schema = @Schema(implementation = String.class))))
        }
    )
    public Response getAllScientificAreas() {
        List<String> areas = scientificAreaBean.getAllNames();
        return Response.ok(areas).build();
    }
}
