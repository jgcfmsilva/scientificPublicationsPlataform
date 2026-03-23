package pt.ipleiria.estg.ei.dae.project.ws;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import pt.ipleiria.estg.ei.dae.project.dtos.RoleDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.FeatureDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.http.ErrorResponseDTO;
import pt.ipleiria.estg.ei.dae.project.entities.Feature;
import pt.ipleiria.estg.ei.dae.project.entities.Role;
import pt.ipleiria.estg.ei.dae.project.enums.RoleEnum;
import pt.ipleiria.estg.ei.dae.project.security.RolesAllowed;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

@Path("/roles")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Roles", description = "Endpoints for managing roles and their associated features")
@ApiResponses({
        @ApiResponse(responseCode = "500", description = "Internal server error",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
public class RoleService {

    @PersistenceContext
    private EntityManager em;

    @Context
    private UriInfo uriInfo;

    @GET
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "List all roles",
            description = "Retrieves a list of all available roles in the system.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "List of roles",
                            content = @Content(mediaType = "application/json",
                                    array = @ArraySchema(schema = @Schema(implementation = RoleDTO.class)))),
                    @ApiResponse(responseCode = "401", description = "Unauthorized",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response getAllRoles() {
        List<Role> roles = em.createNamedQuery("Role.getAll", Role.class).getResultList();
        List<RoleDTO> dtoList = roles.stream().map(RoleDTO::fromEntity).collect(Collectors.toList());
        return Response.ok(dtoList).build();
    }

    @GET
    @Path("/{roleName}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Get role details",
            description = "Retrieves details of a specific role by its name.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Role found",
                            content = @Content(mediaType = "application/json",
                                    schema = @Schema(implementation = RoleDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid role name",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "404", description = "Role not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "401", description = "Unauthorized",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response getRole(@Parameter(description = "Role name") @PathParam("roleName") String roleName) {
        try {
            String key = RoleEnum.fromValue(roleName).getValue();
            Role role = em.find(Role.class, key);
            if (role == null) {
                return Response.status(Response.Status.NOT_FOUND)
                        .entity(new ErrorResponseDTO("Role not found"))
                        .build();
            }
            return Response.ok(RoleDTO.fromEntity(role)).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO(e.getMessage()))
                    .build();
        }
    }

    @PUT
    @Path("/{roleName}/features")
    @Transactional
    @SecurityRequirement(name = "bearerAuth")
    @RolesAllowed({"ADMIN"})
    @Operation(
        summary = "Update features of a role",
            description = "Updates the list of features assigned to a specific role.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    description = "List of feature names to assign",
                    content = @Content(array = @ArraySchema(schema = @Schema(example = "[\"CREATE_PUBLICATION\", \"EDIT_TAG\"]")))
            ),
            responses = {
                    @ApiResponse(responseCode = "200", description = "Role updated successfully",
                            content = @Content(schema = @Schema(implementation = RoleDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid input or no valid features found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "404", description = "Role not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "401", description = "Unauthorized",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response updateRoleFeatures(
            @Parameter(description = "Role name") @PathParam("roleName") String roleName,
            List<String> featureNames
    ) {
        try {
            String key = RoleEnum.fromValue(roleName).getValue();
            Role role = em.find(Role.class, key);
            if (role == null) {
                return Response.status(Response.Status.NOT_FOUND)
                        .entity(new ErrorResponseDTO("Role not found"))
                        .build();
            }

            List<Feature> features = em.createQuery(
                            "SELECT f FROM Feature f WHERE f.name IN :names", Feature.class)
                    .setParameter("names", featureNames)
                    .getResultList();

            if (features.isEmpty()) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(new ErrorResponseDTO("No valid features found"))
                        .build();
            }

            role.setFeatures(Set.copyOf(features));
            em.merge(role);

            return Response.ok(RoleDTO.fromEntity(role)).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO(e.getMessage()))
                    .build();
        }
    }

    @GET
    @Path("/{roleName}/features")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "List features of a role",
            description = "Retrieves all features associated with a given role.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "List of features for the role",
                            content = @Content(mediaType = "application/json",
                                    array = @ArraySchema(schema = @Schema(implementation = FeatureDTO.class)))),
                    @ApiResponse(responseCode = "400", description = "Invalid role name",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "401", description = "Unauthorized",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response getRoleFeatures(@Parameter(description = "Role name") @PathParam("roleName") String roleName) {
        try {
            String key = RoleEnum.fromValue(roleName).getValue();
            Role role = em.createQuery(
                            "SELECT r FROM Role r LEFT JOIN FETCH r.features WHERE r.name = :name",
                            Role.class)
                    .setParameter("name", key)
                    .getSingleResult();

            List<FeatureDTO> featureDTOs = role.getFeatures().stream()
                    .map(FeatureDTO::fromEntity)
                    .collect(Collectors.toList());

            return Response.ok(featureDTOs).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO(e.getMessage()))
                    .build();
        }
    }
}
