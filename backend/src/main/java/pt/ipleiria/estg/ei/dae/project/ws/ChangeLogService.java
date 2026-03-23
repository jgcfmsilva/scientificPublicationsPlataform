package pt.ipleiria.estg.ei.dae.project.ws;

import jakarta.inject.Inject;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import pt.ipleiria.estg.ei.dae.project.dtos.ChangeLogDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.http.ErrorResponseDTO;
import pt.ipleiria.estg.ei.dae.project.ejbs.ChangeLogBean;
import pt.ipleiria.estg.ei.dae.project.ejbs.PublicationBean;
import pt.ipleiria.estg.ei.dae.project.ejbs.UserBean;
import pt.ipleiria.estg.ei.dae.project.entities.ChangeLog;
import pt.ipleiria.estg.ei.dae.project.entities.Publication;
import pt.ipleiria.estg.ei.dae.project.entities.User;
import pt.ipleiria.estg.ei.dae.project.enums.RoleEnum;
import pt.ipleiria.estg.ei.dae.project.providers.JwtToken;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.*;
import pt.ipleiria.estg.ei.dae.project.security.RolesAllowed;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@Path("/changelog")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "ChangeLog", description = "Endpoints for managing publication change history")
@ApiResponses({
        @ApiResponse(responseCode = "500", description = "Internal server error",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
public class ChangeLogService {

    private static final Logger logger = Logger.getLogger(ChangeLogService.class.getName());

    @Inject
    private ChangeLogBean changeLogBean;

    @Inject
    private PublicationBean publicationBean;

    @Inject
    private UserBean userBean;

    @Inject
    private JwtToken jwtToken;

    @GET
    @Path("/publication/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Get changelog by publication",
            description = "Returns change history entries for a given publication.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Changelog retrieved",
                            content = @Content(array = @ArraySchema(schema = @Schema(implementation = ChangeLogDTO.class)))),
                    @ApiResponse(responseCode = "401", description = "Missing/invalid token",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "404", description = "Publication not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
     public Response getByPublication(
            @PathParam("id") Long publicationId,
            @HeaderParam("Authorization") String authHeader
    ) {
        Publication publication = publicationBean.find(publicationId);
        if (publication == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Publication not found."))
                    .build();
        }

        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        RoleEnum role = RoleEnum.valueOf(jwtToken.getRole(token).toUpperCase());
        boolean canModerate = role == RoleEnum.ADMIN || role == RoleEnum.RESPONSAVEL;
        boolean isOwner = publication.getCreatedBy() != null &&
                publication.getCreatedBy().getUsername().equals(username);
        if (!canModerate && !isOwner) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(new ErrorResponseDTO("You do not have permission to view this history."))
                    .build();
        }

        List<ChangeLog> logs = changeLogBean.findByPublication(publicationId);
        return Response.ok(logs.stream().map(this::toDTO).collect(Collectors.toList())).build();
    }

    @GET
    @Path("/user/{username}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Get changelog by user",
            description = "Returns change history entries for a given username. Only ADMIN/RESPONSAVEL can query other users.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Changelog retrieved",
                            content = @Content(array = @ArraySchema(schema = @Schema(implementation = ChangeLogDTO.class)))),
                    @ApiResponse(responseCode = "401", description = "Missing/invalid token",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "403", description = "Not allowed",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response getByUser(
            @PathParam("username") String username,
            @HeaderParam("Authorization") String authHeader
    ) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponseDTO("Missing or invalid Authorization header"))
                    .build();
        }
        String token = authHeader.substring("Bearer ".length()).trim();
        String requester = jwtToken.getUsername(token);
        RoleEnum role = RoleEnum.valueOf(jwtToken.getRole(token).toUpperCase());
        boolean canModerate = role == RoleEnum.ADMIN;
        if (!canModerate && !username.equalsIgnoreCase(requester)) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(new ErrorResponseDTO("You do not have permission to view this history."))
                    .build();
        }

        List<ChangeLog> logs = changeLogBean.findByUser(username);
        return Response.ok(logs.stream().map(this::toDTO).collect(Collectors.toList())).build();
    }

    @GET
    @Path("/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "Get my changelog",
        description = "Returns change history entries for the authenticated user.",
        responses = {
                @ApiResponse(responseCode = "200", description = "Changelog retrieved",
                        content = @Content(array = @ArraySchema(schema = @Schema(implementation = ChangeLogDTO.class)))),
                @ApiResponse(responseCode = "401", description = "Missing/invalid token",
                        content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
)
    public Response getMyHistory(@HeaderParam("Authorization") String authHeader) {
        String token = authHeader.substring("Bearer ".length()).trim();
        String requesterUsername = jwtToken.getUsername(token);

        User requester = userBean.findByUsername(requesterUsername);
        if (requester == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("User not found"))
                    .build();
        }

        List<ChangeLog> logs = changeLogBean.findByUser(requesterUsername);
        boolean isAdminOrResponsavel =
                requester.getRole() == RoleEnum.ADMIN || requester.getRole() == RoleEnum.RESPONSAVEL;

        if (!isAdminOrResponsavel && !requesterUsername.equals(requesterUsername)) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(new ErrorResponseDTO("You are not allowed to view other users' changelog"))
                    .build();
        }

        List<ChangeLogDTO> dtos = logs.stream()
                .map(this::toDTO)
                .collect(Collectors.toList());

        logger.info("Fetched " + dtos.size() + " changelog entries for username=" + requesterUsername);
        return Response.ok(dtos).build();
    }

    @POST
    @Transactional
    @SecurityRequirement(name = "bearerAuth")
    @RolesAllowed({"RESPONSAVEL", "ADMIN"})
    @Operation(
            summary = "Create manual changelog entry",
            description = "Creates a manual changelog entry for a publication. Only RESPONSAVEL/ADMIN.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(schema = @Schema(implementation = ChangeLogInput.class))
            ),
            responses = {
                    @ApiResponse(responseCode = "201", description = "Changelog entry created",
                            content = @Content(schema = @Schema(implementation = ChangeLogDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid request",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "401", description = "Missing/invalid token",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "404", description = "Publication not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response createManualChange(
            @HeaderParam("Authorization") String authHeader,
            ChangeLogInput input
    ) {
        String token = authHeader.substring("Bearer ".length()).trim();
        if (token == null || token.isBlank()) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponseDTO("Missing or invalid Authorization header"))
                    .build();
        }

        String username;
        try {
            username = jwtToken.getUsername(token);
        } catch (Exception e) {
            logger.warning("Invalid token while creating manual changelog");
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponseDTO("Invalid or expired token"))
                    .build();
        }

        if (input == null || input.publicationId == null || input.action == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Missing required fields (publicationId, action)"))
                    .build();
        }

        String action = input.action.trim().toUpperCase(Locale.ROOT);
        if (!action.equals("CREATE") && !action.equals("UPDATE") && !action.equals("DELETE")) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Invalid action. Allowed: CREATE, UPDATE, DELETE"))
                    .build();
        }

        Publication publication = publicationBean.find(input.publicationId);
        if (publication == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Publication not found"))
                    .build();
        }

        User user = userBean.findByUsername(username);
        if (user == null) {
            throw new EntityNotFoundException("User not found.");
        }

        String fieldsJson = (input.fieldsJson == null || input.fieldsJson.isBlank()) ? "[]" : input.fieldsJson;
        String description = (input.description == null) ? "" : input.description;

        ChangeLog log = changeLogBean.create(publication, user, fieldsJson, description, action);
        logger.info("Manual changelog created: pubId=" + publication.getId() + " by " + username + " action=" + action);

        return Response.status(Response.Status.CREATED)
                .entity(toDTO(log))
                .build();
    }

    private ChangeLogDTO toDTO(ChangeLog log) {
        return new ChangeLogDTO(log);
    }

    @Schema(description = "Input payload for creating a manual changelog entry")
    public static class ChangeLogInput {
        @Schema(example = "12", required = true)
        public Long publicationId;

        @Schema(example = "[{\"field\":\"status\",\"oldValue\":\"PENDING_APPROVAL\",\"newValue\":\"ACTIVE\"}]")
        public String fieldsJson;

        @Schema(example = "Publicação aprovada.")
        public String description;

        @Schema(example = "UPDATE", required = true)
        public String action;
    }

}

