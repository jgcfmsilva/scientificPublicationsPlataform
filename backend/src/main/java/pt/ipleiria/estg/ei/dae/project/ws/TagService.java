package pt.ipleiria.estg.ei.dae.project.ws;

import jakarta.inject.Inject;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import java.util.List;
import java.util.Set;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.Parameter;

import pt.ipleiria.estg.ei.dae.project.dtos.TagDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.http.ErrorResponseDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.http.SuccessResponseDTO;
import pt.ipleiria.estg.ei.dae.project.ejbs.TagBean;
import pt.ipleiria.estg.ei.dae.project.ejbs.PublicationBean;
import pt.ipleiria.estg.ei.dae.project.ejbs.UserBean;
import pt.ipleiria.estg.ei.dae.project.entities.Tag;
import pt.ipleiria.estg.ei.dae.project.entities.User;
import pt.ipleiria.estg.ei.dae.project.enums.RoleEnum;
import pt.ipleiria.estg.ei.dae.project.providers.JwtToken;
import pt.ipleiria.estg.ei.dae.project.security.RolesAllowed;

@Path("/tags")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@io.swagger.v3.oas.annotations.tags.Tag(name = "Tags", description = "Operations related to tag management and subscriptions")
@ApiResponses({
    @ApiResponse(responseCode = "500", description = "Internal server error",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
    @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT token",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
    @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
public class TagService {

    @Inject
    private TagBean tagBean;

    @Inject
    private UserBean userBean;

    @Inject
    private PublicationBean publicationBean;

    @Inject
    private JwtToken jwtToken;

    @Context
    private UriInfo uriInfo;

    @GET
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "List all tags",
        description = "Returns all tags available in the system.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Tags retrieved successfully",
                content = @Content(array = @ArraySchema(schema = @Schema(implementation = TagDTO.class))))
        }
    )
    public Response getAllTags(
            @HeaderParam("Authorization") String authHeader,
            @QueryParam("includeDeleted") @DefaultValue("false") boolean includeDeleted
    ) {
        boolean isMod = isModerator(authHeader);
        boolean allowDeleted = includeDeleted && isMod;
        if (includeDeleted && !allowDeleted) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(new ErrorResponseDTO("You do not have permission to view deleted tags."))
                    .build();
        }
        List<Tag> tags = tagBean.getAll(allowDeleted);
        if (!isMod) {
            tags = tags.stream().filter(Tag::isVisible).toList();
        }
        return Response.ok(TagDTO.from(tags)).build();
    }

    @GET
    @Path("/search")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "Search tags",
        description = "Searches tags by a partial match on name or description.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Tags retrieved successfully",
                content = @Content(array = @ArraySchema(schema = @Schema(implementation = TagDTO.class)))),
            @ApiResponse(responseCode = "400", description = "Missing or empty search query",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response searchTags(
            @Parameter(description = "Search string", required = true) @QueryParam("q") String query,
            @HeaderParam("Authorization") String authHeader,
            @QueryParam("includeDeleted") @DefaultValue("false") boolean includeDeleted
    ) {
        if (query == null || query.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Missing or empty search query"))
                    .build();
        }

        boolean isMod = isModerator(authHeader);
        boolean allowDeleted = includeDeleted && isMod;
        if (includeDeleted && !allowDeleted) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(new ErrorResponseDTO("You do not have permission to view deleted tags."))
                    .build();
        }
        List<Tag> tags = tagBean.search(query, allowDeleted);
        if (!isMod) {
            tags = tags.stream().filter(Tag::isVisible).toList();
        }
        return Response.ok(TagDTO.from(tags)).build();
    }

    private boolean isModerator(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return false;
        String token = authHeader.substring("Bearer ".length()).trim();
        String role = jwtToken.getRole(token);
        if (role == null) return false;
        RoleEnum roleEnum = RoleEnum.fromValue(role);
        return roleEnum == RoleEnum.ADMIN || roleEnum == RoleEnum.RESPONSAVEL;
    }

    @POST
    @RolesAllowed({"RESPONSAVEL", "ADMIN"})
    @SecurityRequirement(name = "bearerAuth")
    @Transactional
    @Operation(
        summary = "Create a new tag",
        description = "Creates a new tag. Only RESPONSAVEL or ADMIN can perform this operation.",
        requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(schema = @Schema(implementation = TagDTO.class),
                    examples = @ExampleObject(value = "{ \"name\": \"Data Science\", \"description\": \"AI and ML research\" }"))
        ),
        responses = {
            @ApiResponse(responseCode = "201", description = "Tag created successfully",
                content = @Content(schema = @Schema(implementation = TagDTO.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request or missing fields",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response createTag(TagDTO dto) {
        if (dto.getName() == null || dto.getName().isBlank()) {
            throw new IllegalArgumentException("Tag name is required.");
        }

        try {
            Tag tag = tagBean.create(dto.getName(), dto.getDescription());
            if (tag == null) {
                return Response.status(Response.Status.CONFLICT)
                    .entity(new ErrorResponseDTO("A tag with the name '" + dto.getName() + "' already exists."))
                    .build();
            }

            UriBuilder builder = uriInfo.getAbsolutePathBuilder().path(tag.getId().toString());
            return Response.created(builder.build()).entity(TagDTO.fromEntity(tag)).build();
        } catch (EntityExistsException e) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(new ErrorResponseDTO(e.getMessage()))
                    .build();
        }
    }

    @DELETE
    @Path("/{id}")
    @RolesAllowed({"RESPONSAVEL", "ADMIN"})
    @SecurityRequirement(name = "bearerAuth")
    @Transactional
    @Operation(
        summary = "Delete a tag",
        description = "Removes a tag by ID.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Tag deleted successfully",
                content = @Content(schema = @Schema(implementation = SuccessResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Tag not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response deleteTag(@PathParam("id") Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Tag ID is required.");
        }

        tagBean.delete(id);
        return Response.ok(new SuccessResponseDTO("Tag deleted successfully")).build();
    }

    @POST
    @Path("/publications/{publicationId}")
    @RolesAllowed({"RESPONSAVEL", "ADMIN"})
    @SecurityRequirement(name = "bearerAuth")
    @Transactional
    @Operation(
        summary = "Associate tag(s) to a publication",
        description = "Associates one or more tags to an existing publication.",
        requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "List of tag names to associate",
            content = @Content(array = @ArraySchema(schema = @Schema(example = "[\"AI\", \"Blockchain\"]")))
        ),
        responses = {
            @ApiResponse(responseCode = "200", description = "Tags added successfully",
                content = @Content(schema = @Schema(implementation = SuccessResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Invalid tag names",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Publication not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "409", description = "Some tags already assigned",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response addTagsToPublication(
            @Parameter(description = "Publication ID") @PathParam("publicationId") Long publicationId,
            @HeaderParam("Authorization") String authHeader,
            Set<String> tagNames
    ) {
        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        publicationBean.addTagsToPublication(publicationId, tagNames, username);
        return Response.ok(new SuccessResponseDTO("Tags added successfully")).build();
    }

    @DELETE
    @Path("/{tagId}/publications/{publicationId}")
    @RolesAllowed({"RESPONSAVEL", "ADMIN"})
    @SecurityRequirement(name = "bearerAuth")
    @Transactional
    @Operation(
        summary = "Remove tag from publication",
        description = "Removes the association between a tag and a publication.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Tag removed successfully",
                content = @Content(schema = @Schema(implementation = SuccessResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Publication or Tag not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response removeTagFromPublication(
            @PathParam("publicationId") Long publicationId,
            @PathParam("tagId") Long tagId,
            @HeaderParam("Authorization") String authHeader
    ) {
        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        publicationBean.removeTagFromPublication(publicationId, tagId, username);
        return Response.ok(new SuccessResponseDTO("Tag removed successfully")).build();
    }

    @POST
    @Path("/{id}/subscribe")
    @SecurityRequirement(name = "bearerAuth")
    @Transactional
    @Operation(
        summary = "Subscribe to a tag",
        description = "Subscribes the current authenticated user to a tag.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Subscribed successfully",
                content = @Content(schema = @Schema(implementation = SuccessResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Tag not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response subscribeToTag(@PathParam("id") Long id, @HeaderParam("Authorization") String authHeader) {
        Tag tag = tagBean.find(id);
        if (tag == null) {
            throw new EntityNotFoundException("Tag not found.");
        }

        String username = jwtToken.getUsername(authHeader.substring("Bearer ".length()).trim());
        User user = userBean.findByUsername(username);
        tagBean.subscribe(user, tag);

        return Response.ok(new SuccessResponseDTO("Subscribed to tag successfully")).build();
    }

    @DELETE
    @Path("/{id}/unsubscribe")
    @SecurityRequirement(name = "bearerAuth")
    @Transactional
    @Operation(
        summary = "Unsubscribe from a tag",
        description = "Removes the current user's subscription to a tag.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Unsubscribed successfully",
                content = @Content(schema = @Schema(implementation = SuccessResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Tag not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response unsubscribeFromTag(@PathParam("id") Long id, @HeaderParam("Authorization") String authHeader) {
        Tag tag = tagBean.find(id);
        if (tag == null) {
            throw new EntityNotFoundException("Tag not found.");
        }

        String username = jwtToken.getUsername(authHeader.substring("Bearer ".length()).trim());
        User user = userBean.findByUsername(username);
        tagBean.unsubscribe(user, tag);

        return Response.ok(new SuccessResponseDTO("Unsubscribed from tag successfully")).build();
    }

    @PUT
    @Path("/{id}/visibility")
    @RolesAllowed({"RESPONSAVEL", "ADMIN"})
    @SecurityRequirement(name = "bearerAuth")
    @Transactional
    @Operation(
        summary = "Update tag visibility",
        description = "Sets tag visibility to true or false.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Tag visibility updated",
                content = @Content(schema = @Schema(implementation = TagDTO.class))),
            @ApiResponse(responseCode = "404", description = "Tag not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response updateTagVisibility(
            @PathParam("id") Long id,
            VisibilityInput input
    ) {
        if (input == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Visibility is required."))
                    .build();
        }

        Tag tag = tagBean.setVisibility(id, input.visible);
        return Response.ok(TagDTO.fromEntity(tag)).build();
    }

    public static class VisibilityInput {
        public boolean visible;
    }
}
