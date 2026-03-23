package pt.ipleiria.estg.ei.dae.project.ws;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import pt.ipleiria.estg.ei.dae.project.dtos.CommentDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.http.ErrorResponseDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.http.SuccessResponseDTO;
import pt.ipleiria.estg.ei.dae.project.ejbs.CommentBean;
import pt.ipleiria.estg.ei.dae.project.ejbs.PublicationBean;
import pt.ipleiria.estg.ei.dae.project.ejbs.UserBean;
import pt.ipleiria.estg.ei.dae.project.entities.Comment;
import pt.ipleiria.estg.ei.dae.project.entities.Publication;
import pt.ipleiria.estg.ei.dae.project.entities.User;
import pt.ipleiria.estg.ei.dae.project.enums.RoleEnum;
import pt.ipleiria.estg.ei.dae.project.providers.JwtToken;
import pt.ipleiria.estg.ei.dae.project.security.RolesAllowed;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@Path("/publications/{publicationId}/comments")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Comments", description = "Endpoints for managing publication comments")
@ApiResponses({
        @ApiResponse(responseCode = "500", description = "Internal server error",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
public class CommentService {

    private static final Logger logger = Logger.getLogger(CommentService.class.getName());

    @PersistenceContext
    private EntityManager em;

    @Inject
    private PublicationBean publicationBean;

    @Inject
    private CommentBean commentBean;

    @Inject
    private UserBean userBean;

    @Inject
    private JwtToken jwtToken;

    @Context
    private UriInfo uriInfo;

    private String extractUsernameOrNull(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return null;
        String token = authHeader.substring("Bearer ".length()).trim();
        try {
            return jwtToken.getUsername(token);
        } catch (Exception e) {
            return null;
        }
    }

    private Response unauthorized(String msg) {
        return Response.status(Response.Status.UNAUTHORIZED)
                .entity(new ErrorResponseDTO(msg))
                .build();
    }

    // GET COMMENTS
    @GET
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "List comments of a publication",
            description = "Returns all visible comments of a specific publication.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "List of comments",
                            content = @Content(mediaType = "application/json",
                                    array = @ArraySchema(schema = @Schema(implementation = CommentDTO.class)))),
                    @ApiResponse(responseCode = "404", description = "Publication not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "401", description = "Missing/invalid token",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response getComments(
            @PathParam("publicationId") Long publicationId,
            @HeaderParam("Authorization") String authHeader
    ) {
        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        if (username == null) {
            logger.warning("Missing/invalid token when listing comments (publicationId=" + publicationId + ")");
            return unauthorized("Missing or invalid Authorization header");
        }

        Publication publication = publicationBean.find(publicationId);
        if (publication == null) {
            logger.warning("Publication not found when listing comments (id=" + publicationId + ")");
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Publication not found"))
                    .build();
        }
        
        RoleEnum role = RoleEnum.valueOf(jwtToken.getRole(token).toUpperCase());
        boolean canSeeHidden = role == RoleEnum.ADMIN || role == RoleEnum.RESPONSAVEL;
        if (role == RoleEnum.COLABORADOR) {
            boolean isOwner = publication.getCreatedBy() != null &&
                    publication.getCreatedBy().getUsername().equals(username);
            boolean canViewPublication = publication.isVisible() &&
                    publication.getStatus() == pt.ipleiria.estg.ei.dae.project.enums.PublicationStatus.ACTIVE &&
                    publication.isShowComments();
            if (!isOwner && !canViewPublication) {
                return Response.status(Response.Status.FORBIDDEN)
                        .entity(new ErrorResponseDTO("You do not have permission to view these comments"))
                        .build();
            }
        }

        StringBuilder jpql = new StringBuilder(
                "SELECT DISTINCT c FROM Comment c " +
                        "JOIN FETCH c.author " +
                        "LEFT JOIN FETCH c.likedBy " +
                        "WHERE c.publication.id = :publicationId AND c.deletedAt IS NULL "
        );

        if (!canSeeHidden) {
            jpql.append("AND c.visible = true ");
        }

        jpql.append("ORDER BY c.createdAt DESC");

        List<Comment> comments = em.createQuery(jpql.toString(), Comment.class)
                .setParameter("publicationId", publicationId)
                .getResultList();

        List<CommentDTO> dtos = comments.stream().map(CommentDTO::new).collect(Collectors.toList());
        logger.info("Fetched " + dtos.size() + " comments for publication ID " + publicationId);

        return Response.ok(dtos).build();
    }

    // ADD COMMENT
    @POST
    @SecurityRequirement(name = "bearerAuth")
    @Transactional
    @RolesAllowed({"COLABORADOR", "RESPONSAVEL", "ADMIN"})
    @Operation(
            summary = "Add a comment to a publication",
            description = "Adds a new comment to a specific publication.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(schema = @Schema(example = "{ \"content\": \"Texto atualizado do comentário\" }"))
            ),
            responses = {
                    @ApiResponse(responseCode = "201", description = "Comment created",
                            content = @Content(schema = @Schema(implementation = CommentDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid request",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "404", description = "Publication not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "401", description = "Missing/invalid token",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response addComment(
            @PathParam("publicationId") Long publicationId,
            @HeaderParam("Authorization") String authHeader,
            CommentDTO dto
    ) {
        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        if (username == null) {
            logger.warning("Missing/invalid token when adding comment (publicationId=" + publicationId + ")");
            return unauthorized("Missing or invalid Authorization header");
        }

        if (dto == null || dto.getContent() == null || dto.getContent().isBlank()) {
            logger.warning("Invalid comment body (empty content) by user " + username);
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Comment content cannot be empty"))
                    .build();
        }

        Publication publication = publicationBean.find(publicationId);
        if (publication == null) {
            logger.warning("Publication not found when adding comment (id=" + publicationId + ")");
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Publication not found"))
                    .build();
        }

        User user = userBean.findByUsername(username);
        if (user == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("User not found"))
                    .build();
        }

        RoleEnum role = RoleEnum.valueOf(jwtToken.getRole(token).toUpperCase());
        if (role == RoleEnum.COLABORADOR) {
            boolean isOwner = publication.getCreatedBy() != null &&
                    publication.getCreatedBy().getUsername().equals(username);
            boolean canViewPublication = publication.isVisible() &&
                    publication.getStatus() == pt.ipleiria.estg.ei.dae.project.enums.PublicationStatus.ACTIVE &&
                    publication.isShowComments();
            if (!isOwner && !canViewPublication) {
                return Response.status(Response.Status.FORBIDDEN)
                        .entity(new ErrorResponseDTO("You do not have permission to comment on this publication"))
                        .build();
            }
        }

        if (dto.getContent() == null || dto.getContent().isBlank()) {
            logger.warning("Empty content provided for comment by user " + username);
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Comment content cannot be empty"))
                    .build();
        }

        Comment comment = commentBean.create(user, publication, dto.getContent(), dto.getType());
        logger.info("New comment added by " + username + " to publication ID " + publicationId);

        UriBuilder builder = uriInfo.getAbsolutePathBuilder().path(comment.getId().toString());
        return Response.created(builder.build())
                .entity(new CommentDTO(comment))
                .build();
    }

    @PUT
    @Path("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Transactional
    @RolesAllowed({"COLABORADOR", "RESPONSAVEL", "ADMIN"})
    @Operation(
            summary = "Edit a comment",
            description = "Allows the author to edit their own comment content.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(schema = @Schema(example = "{ \"content\": \"Texto atualizado do comentário\" }"))
            ),
            responses = {
                    @ApiResponse(responseCode = "200", description = "Comment updated successfully",
                            content = @Content(schema = @Schema(implementation = CommentDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid request",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "403", description = "User not allowed to edit this comment",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "404", description = "Comment not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "401", description = "Missing/invalid token",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response editComment(
            @PathParam("publicationId") Long publicationId,
            @PathParam("id") Long id,
            @HeaderParam("Authorization") String authHeader,
            CommentDTO dto
    ) {
        String username = extractUsernameOrNull(authHeader);
        if (username == null) {
            logger.warning("Missing/invalid token when editing comment (id=" + id + ")");
            return unauthorized("Missing or invalid Authorization header");
        }

        if (dto == null || dto.getContent() == null || dto.getContent().isBlank()) {
            logger.warning("Invalid edit body (empty content) by user " + username + " for comment id=" + id);
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Comment content is required"))
                    .build();
        }

        Comment comment = em.find(Comment.class, id);
        if (comment == null || comment.getDeletedAt() != null) {
            logger.warning("Attempt to edit non-existing comment (id=" + id + ")");
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Comment not found"))
                    .build();
        }

        if (comment.getPublication() == null || comment.getPublication().getId() == null ||
                !comment.getPublication().getId().equals(publicationId)) {
            logger.warning("Comment id=" + id + " does not belong to publicationId=" + publicationId);
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Comment not found"))
                    .build();
        }

        if (comment.getAuthor() == null || comment.getAuthor().getUsername() == null ||
                !comment.getAuthor().getUsername().equals(username)) {
            logger.warning("Unauthorized comment edit attempt by " + username + " (comment id=" + id + ")");
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(new ErrorResponseDTO("You are not allowed to edit this comment"))
                    .build();
        }

        comment.setContent(dto.getContent().trim());
        comment.setUpdatedAt(LocalDateTime.now());
        em.merge(comment);

        logger.info("Comment (id=" + id + ") updated by user " + username);
        return Response.ok(new CommentDTO(comment)).build();
    }

    @PUT
    @Path("/{id}/visibility")
    @SecurityRequirement(name = "bearerAuth")
    @Transactional
    @RolesAllowed({"COLABORADOR", "RESPONSAVEL", "ADMIN"})
    @Operation(
        summary = "Show or hide a comment",
        description = "Toggles the visibility of a comment. Authors can change their own comment visibility; moderators can change any.",
        requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(schema = @Schema(implementation = VisibilityInput.class))
        ),
        responses = {
            @ApiResponse(responseCode = "200", description = "Comment visibility updated",
                content = @Content(schema = @Schema(implementation = CommentDTO.class))),
            @ApiResponse(responseCode = "403", description = "User not allowed to update this comment visibility",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Comment not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response updateVisibility(
            @PathParam("publicationId") Long publicationId,
            @PathParam("id") Long id,
            VisibilityInput input,
            @HeaderParam("Authorization") String authHeader
    ) {
        if (input == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Visibility is required."))
                    .build();
        }

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return unauthorized("Missing or invalid Authorization header");
        }
        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        if (username == null) {
            return unauthorized("Missing or invalid Authorization header");
        }

        Comment comment = em.find(Comment.class, id);
        if (comment == null || comment.getDeletedAt() != null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Comment not found"))
                    .build();
        }
        if (comment.getPublication() == null || !comment.getPublication().getId().equals(publicationId)) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Comment not found for this publication"))
                    .build();
        }

        RoleEnum role = RoleEnum.valueOf(jwtToken.getRole(token).toUpperCase());
        boolean canModerate = role == RoleEnum.ADMIN || role == RoleEnum.RESPONSAVEL;
        boolean isAuthor = comment.getAuthor() != null &&
                username.equals(comment.getAuthor().getUsername());
        if (!canModerate && !isAuthor) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(new ErrorResponseDTO("You are not allowed to update this comment visibility"))
                    .build();
        }

        User user = em.createNamedQuery("User.findByUsername", User.class)
                .setParameter("username", username)
                .getSingleResult();

        Comment updated = commentBean.setVisibility(id, input.visible, user);
        return Response.ok(new CommentDTO(updated)).build();
    }

    @DELETE
    @Path("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Transactional
    @RolesAllowed({"COLABORADOR", "RESPONSAVEL", "ADMIN"})
    @Operation(
        summary = "Delete a comment",
        description = "Deletes (soft) a comment. Authors can delete their own comments; moderators can delete any.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Comment deleted successfully",
                content = @Content(schema = @Schema(implementation = SuccessResponseDTO.class))),
            @ApiResponse(responseCode = "403", description = "User not allowed to delete this comment",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Comment not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response deleteComment(
            @PathParam("publicationId") Long publicationId,
            @PathParam("id") Long id,
            @HeaderParam("Authorization") String authHeader
    ) {
        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        if (username == null) {
            logger.warning("Missing/invalid token when deleting comment (id=" + id + ")");
            return unauthorized("Missing or invalid Authorization header");
        }
        Comment comment = em.find(Comment.class, id);
        if (comment == null || comment.getDeletedAt() != null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Comment not found"))
                    .build();
        }
        if (comment.getPublication() == null || !comment.getPublication().getId().equals(publicationId)) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Comment not found for this publication"))
                    .build();
        }

        RoleEnum role = RoleEnum.valueOf(jwtToken.getRole(token).toUpperCase());
        boolean canModerate = role == RoleEnum.ADMIN || role == RoleEnum.RESPONSAVEL;
        boolean isOwner = comment.getAuthor() != null && comment.getAuthor().getUsername().equals(username);

        if (!canModerate && !isOwner) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(new ErrorResponseDTO("You are not allowed to delete this comment"))
                    .build();
        }

        commentBean.delete(id);
        return Response.ok(new SuccessResponseDTO("Comment deleted successfully")).build();
    }

    public static class VisibilityInput {
        public boolean visible;
    }
}



