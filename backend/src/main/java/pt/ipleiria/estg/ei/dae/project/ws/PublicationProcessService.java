package pt.ipleiria.estg.ei.dae.project.ws;

import jakarta.inject.Inject;
import jakarta.persistence.EntityNotFoundException;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import pt.ipleiria.estg.ei.dae.project.dtos.PublicationProcessDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.http.ErrorResponseDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.http.SuccessResponseDTO;
import pt.ipleiria.estg.ei.dae.project.ejbs.PublicationProcessBean;
import pt.ipleiria.estg.ei.dae.project.ejbs.PublicationBean;
import pt.ipleiria.estg.ei.dae.project.ejbs.UserBean;
import pt.ipleiria.estg.ei.dae.project.entities.*;
import pt.ipleiria.estg.ei.dae.project.enums.ProcessStatus;
import pt.ipleiria.estg.ei.dae.project.enums.RoleEnum;
import pt.ipleiria.estg.ei.dae.project.providers.JwtToken;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@Path("/processes")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Publication Processes", description = "Operations related to publication approval processes")
@ApiResponses({
        @ApiResponse(responseCode = "500", description = "Internal server error",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT token",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
public class PublicationProcessService {

    private static final Logger logger = Logger.getLogger(PublicationProcessService.class.getName());

    @Inject
    private PublicationProcessBean processBean;

    @Inject
    private PublicationBean publicationBean;

    @Inject
    private UserBean userBean;

    @Inject
    private JwtToken jwtToken;

    @GET
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "List all publication processes with optional filters",
        description = """
            Returns all publication approval processes.
            Supports optional filters:
            - status (pending, approved, rejected, corrected)
            - publicationId
            - createdBy
            - resolvedBy
            - sort (createdAt/resolvedAt)
            - order (asc/desc)
            Visibility depends on user role.
            """,
        responses = {
            @ApiResponse(responseCode = "200", description = "Processes retrieved successfully",
                content = @Content(array = @ArraySchema(schema = @Schema(implementation = PublicationProcessDTO.class)))),
            @ApiResponse(responseCode = "400", description = "Invalid filters provided",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        }
    )
    public Response getProcessesByPublication(
            @HeaderParam("Authorization") String authHeader,
            @QueryParam("status") String status,
            @QueryParam("publicationId") Long publicationId,
            @QueryParam("createdBy") String createdBy,
            @QueryParam("resolvedBy") String resolvedBy,
            @QueryParam("sort") @DefaultValue("createdAt") String sort,
            @QueryParam("order") @DefaultValue("desc") String order
    ) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer "))
                throw new SecurityException("Missing or invalid Authorization header.");

            String token = authHeader.substring("Bearer ".length()).trim();
            String username = jwtToken.getUsername(token);
            String roleStr = jwtToken.getRole(token);

            if (username == null || roleStr == null)
                throw new SecurityException("Invalid or missing user information in token.");

            RoleEnum role = RoleEnum.valueOf(roleStr.toUpperCase());
            User requester = userBean.findByUsername(username);

            if (requester == null)
                throw new EntityNotFoundException("User not found.");

            ProcessStatus parsedStatus = null;
            if (status != null && !status.isBlank())
                parsedStatus = ProcessStatus.fromValue(status);

            List<PublicationProcess> processes = processBean.findProcessesWithFilters(
                    parsedStatus, publicationId, createdBy, resolvedBy, sort, order, requester, role
            );

            List<PublicationProcessDTO> dtos = processes.stream()
                    .map(PublicationProcessDTO::fromEntity)
                    .collect(Collectors.toList());

            return Response.ok(dtos).build();
        } catch (Exception e) {
            logger.severe("Error fetching processes: " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new ErrorResponseDTO("Error fetching processes: " + e.getMessage()))
                    .build();
        }
    }

    @GET
    @Path("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "Get process details by ID",
        description = """
            Retrieves detailed information about a specific publication approval process.
            - Collaborators can only view processes of their own publications.
            - Admins and Responsáveis can view all processes.
            """,
        responses = {
            @ApiResponse(responseCode = "200", description = "Process retrieved successfully",
                content = @Content(schema = @Schema(implementation = PublicationProcessDTO.class))),
            @ApiResponse(responseCode = "404", description = "Process not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        }
    )
    public Response getProcessById(
            @PathParam("id") Long id,
            @HeaderParam("Authorization") String authHeader
    ) {
        try {
            if (id == null)
                throw new IllegalArgumentException("Process ID is required.");

            if (authHeader == null || !authHeader.startsWith("Bearer "))
                return Response.status(Response.Status.UNAUTHORIZED)
                        .entity(new ErrorResponseDTO("Missing or invalid Authorization header."))
                        .build();

            String token = authHeader.substring("Bearer ".length()).trim();
            if (jwtToken.isTokenInvalid(token)) {
                return Response.status(Response.Status.UNAUTHORIZED)
                        .entity(new ErrorResponseDTO("Invalid or expired JWT token."))
                        .build();
            }
            String username = jwtToken.getUsername(token);
            String roleStr = jwtToken.getRole(token);

            if (username == null || roleStr == null)
                return Response.status(Response.Status.UNAUTHORIZED)
                        .entity(new ErrorResponseDTO("Invalid or expired JWT token."))
                        .build();

            RoleEnum role = RoleEnum.fromValue(roleStr);
            User requester = userBean.findByUsername(username);

            if (requester == null)
                throw new EntityNotFoundException("User not found.");

            PublicationProcess process = processBean.findById(id);
            if (process == null)
                return Response.status(Response.Status.NOT_FOUND)
                        .entity(new ErrorResponseDTO("Process not found."))
                        .build();

            boolean isOwner = process.getCreatedBy() != null &&
                            process.getCreatedBy().getId().equals(requester.getId());
            boolean canModerate = role == RoleEnum.ADMIN || role == RoleEnum.RESPONSAVEL;

            if (!isOwner && !canModerate)
                return Response.status(Response.Status.FORBIDDEN)
                        .entity(new ErrorResponseDTO("You do not have permission to view this process."))
                        .build();

            PublicationProcessDTO dto = PublicationProcessDTO.fromEntity(process);
            return Response.ok(dto).build();
        } catch (EntityNotFoundException e) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO(e.getMessage()))
                    .build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO(e.getMessage()))
                    .build();
        } catch (SecurityException e) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(new ErrorResponseDTO(e.getMessage()))
                    .build();
        } catch (Exception e) {
            logger.severe("Error fetching process by ID: " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new ErrorResponseDTO("Unexpected error fetching process details."))
                    .build();
        }
    }

    @PUT
    @Path("/{processId}/resolve")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "Resolve a publication process (approve or reject)",
        description = """
            Allows a user with ADMIN or RESPONSAVEL role to resolve a pending process.
            - Approving sets the publication to ACTIVE.
            - Rejecting requires a reason and sets the publication to REJECTED and invisible.
            Only pending processes can be resolved.
        """,
        requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(schema = @Schema(implementation = PublicationProcessDTO.class))
        ),
        responses = {
            @ApiResponse(responseCode = "200", description = "Process resolved successfully",
                content = @Content(schema = @Schema(implementation = SuccessResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request or missing parameters",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Process not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "409", description = "Process cannot be resolved in its current state",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response resolveProcess(
            @PathParam("processId") Long processId,
            PublicationProcessDTO dto,
            @HeaderParam("Authorization") String authHeader
    ) {
        try {
            if (processId == null)
                throw new IllegalArgumentException("Process ID is required.");
            if (dto == null || dto.getStatus() == null)
                throw new IllegalArgumentException("New process status is required.");

            String token = authHeader.substring("Bearer ".length()).trim();
            String username = jwtToken.getUsername(token);
            String roleString = jwtToken.getRole(token);

            if (username == null || roleString == null)
                throw new SecurityException("Invalid or missing user information in token.");

            RoleEnum role = RoleEnum.valueOf(roleString.toUpperCase());
            if (!(role == RoleEnum.ADMIN || role == RoleEnum.RESPONSAVEL)) {
                throw new SecurityException("You do not have permission to resolve processes.");
            }

            User resolver = userBean.findByUsername(username);
            if (resolver == null)
                throw new EntityNotFoundException("User not found.");

            ProcessStatus newStatus = ProcessStatus.fromValue(dto.getStatus());

            processBean.resolveProcess(
                    processId,
                    newStatus,
                    resolver,
                    dto.getReason(),
                    dto.getComments()
            );

            return Response.ok(new SuccessResponseDTO("Process resolved successfully.")).build();
        } catch (EntityNotFoundException e) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO(e.getMessage()))
                    .build();
        } catch (SecurityException e) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(new ErrorResponseDTO(e.getMessage()))
                    .build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO(e.getMessage()))
                    .build();
        } catch (IllegalStateException e) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(new ErrorResponseDTO(e.getMessage()))
                    .build();
        } catch (Exception e) {
            Throwable root = e;
            while (root.getCause() != null && root.getCause() != root) {
                root = root.getCause();
            }

            if (root instanceof EntityNotFoundException) {
                return Response.status(Response.Status.NOT_FOUND)
                        .entity(new ErrorResponseDTO(root.getMessage()))
                        .build();
            }
            if (root instanceof SecurityException) {
                return Response.status(Response.Status.FORBIDDEN)
                        .entity(new ErrorResponseDTO(root.getMessage()))
                        .build();
            }
            if (root instanceof IllegalArgumentException) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(new ErrorResponseDTO(root.getMessage()))
                        .build();
            }
            if (root instanceof IllegalStateException) {
                return Response.status(Response.Status.CONFLICT)
                        .entity(new ErrorResponseDTO(root.getMessage()))
                        .build();
            }

            logger.severe("Unexpected error resolving process: " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new ErrorResponseDTO("Unexpected error resolving process."))
                    .build();
        }
    }
}
