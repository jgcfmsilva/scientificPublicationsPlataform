package pt.ipleiria.estg.ei.dae.project.ws;

import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import pt.ipleiria.estg.ei.dae.project.dtos.TagDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.UserActivityDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.UserDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.http.ErrorResponseDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.http.SuccessResponseDTO;
import pt.ipleiria.estg.ei.dae.project.ejbs.TagBean;
import pt.ipleiria.estg.ei.dae.project.entities.User;
import pt.ipleiria.estg.ei.dae.project.enums.RoleEnum;
import pt.ipleiria.estg.ei.dae.project.ejbs.UserBean;
import pt.ipleiria.estg.ei.dae.project.ejbs.UserActivityBean;
import pt.ipleiria.estg.ei.dae.project.helpers.MultipartHelper;
import pt.ipleiria.estg.ei.dae.project.messaging.EmailMessage;
import pt.ipleiria.estg.ei.dae.project.messaging.EmailQueueProducer;
import pt.ipleiria.estg.ei.dae.project.providers.JwtToken;
import pt.ipleiria.estg.ei.dae.project.providers.PATCH;
import pt.ipleiria.estg.ei.dae.project.security.RolesAllowed;
import pt.ipleiria.estg.ei.dae.project.utils.PasswordPolicy;
import pt.ipleiria.estg.ei.dae.project.utils.PasswordResetLinkBuilder;

import java.io.InputStream;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.jboss.resteasy.plugins.providers.multipart.InputPart;
import org.jboss.resteasy.plugins.providers.multipart.MultipartFormDataInput;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

@Path("/users")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Users", description = "Endpoints for managing users")
@ApiResponses({
        @ApiResponse(responseCode = "500", description = "Internal server error",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
public class UserService {

    @Inject
    private UserBean userBean;

    @Inject
    private UserActivityBean userActivityBean;

    @Inject
    private JwtToken jwtToken;

    @Inject
    private TagBean tagBean;

    @Inject
    private EmailQueueProducer emailQueueProducer;

    @Context
    private UriInfo uriInfo;

    @GET
    @SecurityRequirement(name = "bearerAuth")
    @RolesAllowed({"ADMIN"})
    @Operation(
            summary = "List all users",
            description = "Retrieves a list of all registered users.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "List of users",
                            content = @Content(mediaType = "application/json",
                                    array = @ArraySchema(schema = @Schema(implementation = UserDTO.class)))),
                    @ApiResponse(responseCode = "401", description = "Unauthorized",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response getAllUsers() {
        List<User> users = userBean.getAll();
        List<UserDTO> dto = users.stream().map(UserDTO::fromEntity).collect(Collectors.toList());
        return Response.ok(dto).build();
    }

    @GET
    @Path("/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Get current user profile",
            description = "Retrieves information about the authenticated user.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "User profile",
                            content = @Content(mediaType = "application/json",
                                    schema = @Schema(implementation = UserDTO.class))),
                    @ApiResponse(responseCode = "404", description = "User not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response getCurrentUser(@HeaderParam("Authorization") String authHeader) {
        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        User u = userBean.findByUsername(username);
        if (u == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("User not found"))
                    .build();
        }
        return Response.ok(UserDTO.fromEntity(u)).build();
    }

    @GET
    @Path("/me/tags")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Get tags followed by current user",
            description = "Returns tags subscribed by the authenticated user.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Tags retrieved successfully",
                            content = @Content(mediaType = "application/json",
                                    array = @ArraySchema(schema = @Schema(implementation = TagDTO.class))))
            }
    )
    public Response getCurrentUserTags(@HeaderParam("Authorization") String authHeader) {
        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        return Response.ok(TagDTO.from(tagBean.findBySubscriber(username))).build();
    }

    @GET
    @Path("/activities")
    @SecurityRequirement(name = "bearerAuth")
    @RolesAllowed({"ADMIN"})
    @Operation(
            summary = "Get all user activities",
            description = "Returns activity entries for all users (admin only).",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Activity retrieved",
                            content = @Content(mediaType = "application/json",
                                    array = @ArraySchema(schema = @Schema(implementation = UserActivityDTO.class)))),
                    @ApiResponse(responseCode = "401", description = "Unauthorized",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response getAllUserActivities(
            @HeaderParam("Authorization") String authHeader,
            @QueryParam("limit") @DefaultValue("200") int limit,
            @QueryParam("offset") @DefaultValue("0") int offset,
            @QueryParam("from") String from,
            @QueryParam("to") String to,
            @QueryParam("action") String action,
            @QueryParam("entity") String entity,
            @QueryParam("method") String method,
            @QueryParam("path") String path,
            @QueryParam("status") Integer status,
            @QueryParam("success") Boolean success,
            @QueryParam("includeSelf") @DefaultValue("false") boolean includeSelf
    ) {
        String token = authHeader.substring("Bearer ".length()).trim();
        String requesterUsername = jwtToken.getUsername(token);

        LocalDateTime fromDate = parseDateTime(from);
        LocalDateTime toDate = parseDateTime(to);
        String excludeUser = includeSelf ? null : requesterUsername;
        List<UserActivityDTO> activities = userActivityBean
                .listAll(fromDate, toDate, limit, offset, excludeUser).stream()
                .map(UserActivityDTO::fromEntity)
                .filter(dto -> matchesFilters(dto, action, entity, method, path, status, success))
                .collect(Collectors.toList());

        return Response.ok(activities).build();
    }

    @GET
    @Path("/me/activities")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Get current user activity",
            description = "Returns activity entries for the authenticated user.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Activity retrieved",
                            content = @Content(mediaType = "application/json",
                                    array = @ArraySchema(schema = @Schema(implementation = UserActivityDTO.class)))),
                    @ApiResponse(responseCode = "401", description = "Unauthorized",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response getCurrentUserActivities(
            @HeaderParam("Authorization") String authHeader,
            @QueryParam("limit") @DefaultValue("200") int limit,
            @QueryParam("offset") @DefaultValue("0") int offset,
            @QueryParam("from") String from,
            @QueryParam("to") String to,
            @QueryParam("action") String action,
            @QueryParam("entity") String entity,
            @QueryParam("method") String method,
            @QueryParam("path") String path,
            @QueryParam("status") Integer status,
            @QueryParam("success") Boolean success
    ) {
        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        User user = userBean.findByUsername(username);
        if (user == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("User not found"))
                    .build();
        }

        LocalDateTime fromDate = parseDateTime(from);
        LocalDateTime toDate = parseDateTime(to);
        List<UserActivityDTO> activities = userActivityBean.listByUser(user, fromDate, toDate, limit, offset).stream()
                .map(UserActivityDTO::fromEntity)
                .filter(dto -> matchesFilters(dto, action, entity, method, path, status, success))
                .collect(Collectors.toList());

        return Response.ok(activities).build();
    }

    @GET
    @Path("/{username}/activities")
    @SecurityRequirement(name = "bearerAuth")
    @RolesAllowed({"ADMIN"})
    @Operation(
            summary = "Get user activity by username",
            description = "Returns activity entries for a given user (admin only).",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Activity retrieved",
                            content = @Content(mediaType = "application/json",
                                    array = @ArraySchema(schema = @Schema(implementation = UserActivityDTO.class)))),
                    @ApiResponse(responseCode = "404", description = "User not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "401", description = "Unauthorized",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response getUserActivities(
            @HeaderParam("Authorization") String authHeader,
            @PathParam("username") String username,
            @QueryParam("limit") @DefaultValue("200") int limit,
            @QueryParam("offset") @DefaultValue("0") int offset,
            @QueryParam("from") String from,
            @QueryParam("to") String to,
            @QueryParam("action") String action,
            @QueryParam("entity") String entity,
            @QueryParam("method") String method,
            @QueryParam("path") String path,
            @QueryParam("status") Integer status,
            @QueryParam("success") Boolean success,
            @QueryParam("includeSelf") @DefaultValue("false") boolean includeSelf
    ) {
        String token = authHeader.substring("Bearer ".length()).trim();
        String requesterUsername = jwtToken.getUsername(token);
        String requesterRole = jwtToken.getRole(token);
        boolean isAdmin = RoleEnum.ADMIN.getValue().equalsIgnoreCase(requesterRole);
        if (!isAdmin && !username.equals(requesterUsername)) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(new ErrorResponseDTO("Acesso negado"))
                    .build();
        }
        if (username.equals(requesterUsername) && !includeSelf) {
            return Response.ok(java.util.Collections.emptyList()).build();
        }

        User user = userBean.findByUsername(username);
        if (user == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("User not found"))
                    .build();
        }

        LocalDateTime fromDate = parseDateTime(from);
        LocalDateTime toDate = parseDateTime(to);
        List<UserActivityDTO> activities = userActivityBean.listByUser(user, fromDate, toDate, limit, offset).stream()
                .map(UserActivityDTO::fromEntity)
                .filter(dto -> matchesFilters(dto, action, entity, method, path, status, success))
                .collect(Collectors.toList());

        return Response.ok(activities).build();
    }

    private LocalDateTime parseDateTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean matchesFilters(
            UserActivityDTO dto,
            String action,
            String entity,
            String method,
            String path,
            Integer status,
            Boolean success
    ) {
        if (dto == null) return false;
        if (action != null && !action.isBlank()) {
            if (dto.getAction() == null || !dto.getAction().equalsIgnoreCase(action)) return false;
        }
        if (entity != null && !entity.isBlank()) {
            if (dto.getEntity() == null || !dto.getEntity().equalsIgnoreCase(entity)) return false;
        }
        if (method != null && !method.isBlank()) {
            Object methodValue = dto.getMetadata() != null ? dto.getMetadata().get("method") : null;
            if (methodValue == null || !methodValue.toString().equalsIgnoreCase(method)) return false;
        }
        if (path != null && !path.isBlank()) {
            Object pathValue = dto.getMetadata() != null ? dto.getMetadata().get("path") : null;
            if (pathValue == null || !pathValue.toString().contains(path)) return false;
        }
        if (status != null) {
            Object statusValue = dto.getMetadata() != null ? dto.getMetadata().get("status") : null;
            if (statusValue == null || !statusValue.toString().equals(String.valueOf(status))) return false;
        }
        if (success != null) {
            Object successValue = dto.getMetadata() != null ? dto.getMetadata().get("success") : null;
            if (successValue == null || !successValue.toString().equals(String.valueOf(success))) return false;
        }
        return true;
    }

    @PUT
    @Path("/{username}/avatar")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @Transactional
    @SecurityRequirement(name = "bearerAuth")
    @RolesAllowed({"ADMIN"})
    @Operation(
            summary = "Upload user avatar",
            description = "Uploads a new avatar image for the user.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.MULTIPART_FORM_DATA,
                            schema = @Schema(implementation = AvatarUploadRequest.class)
                    )
            ),
            responses = {
                    @ApiResponse(responseCode = "200", description = "Avatar updated",
                            content = @Content(schema = @Schema(implementation = UserDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid file",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "404", description = "User not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response uploadAvatar(
            @Parameter(description = "Username of the user") @PathParam("username") String username,
            MultipartFormDataInput input
    ) throws Exception {
        User user = userBean.findByUsername(username);
        if (user == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("User not found"))
                    .build();
        }
        return handleAvatarUpload(user, username, input, true);
    }

    @GET
    @Path("/{username}/avatar/{fileName}")
    @Produces({"image/png", "image/jpeg", "image/webp", "image/gif", "image/svg+xml", MediaType.APPLICATION_OCTET_STREAM})
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Download user avatar",
            description = "Returns the avatar image for the user.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Avatar image"),
                    @ApiResponse(responseCode = "404", description = "Avatar not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response getAvatar(
            @Parameter(description = "Username of the user") @PathParam("username") String username,
            @PathParam("fileName") String fileName
    ) throws Exception {
        User user = userBean.findByUsername(username);
        if (user == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("User not found"))
                    .build();
        }

        String avatarUrl = user.getAvatarUrl();
        if (avatarUrl == null || !avatarUrl.endsWith("/avatar/" + fileName)) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Avatar not found"))
                    .build();
        }

        java.nio.file.Path avatarPath = userBean.resolveAvatarPath(fileName);
        if (!Files.exists(avatarPath) || !Files.isRegularFile(avatarPath)) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Avatar not found"))
                    .build();
        }

        String contentType = Files.probeContentType(avatarPath);
        StreamingOutput stream = output -> {
            try (InputStream input = Files.newInputStream(avatarPath)) {
                input.transferTo(output);
            }
        };

        return Response.ok(stream)
                .type(contentType != null ? contentType : MediaType.APPLICATION_OCTET_STREAM)
                .build();
    }

    @PUT
    @Path("/me")
    @Transactional
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Update current user profile",
            description = "Non-admin users can only update avatarUrl. Admins may update name and email.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = UserDTO.class),
                            examples = @ExampleObject(value = "{ \"avatarUrl\": \"https://cdn.exemplo.pt/avatar.jpg\" }")
                    )
            ),
            responses = {
                    @ApiResponse(responseCode = "200", description = "User updated successfully",
                            content = @Content(schema = @Schema(implementation = UserDTO.class))),
                    @ApiResponse(responseCode = "404", description = "User not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response updateCurrentUser(
            @HeaderParam("Authorization") String authHeader,
            UserDTO dto
    ) {
        if (dto == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Request body is required"))
                    .build();
        }
        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        String role = jwtToken.getRole(token);
        boolean isAdmin = RoleEnum.ADMIN.getValue().equalsIgnoreCase(role);

        if ((dto.getName() != null || dto.getEmail() != null) && !isAdmin) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(new ErrorResponseDTO("Para alterar os seus dados pessoais contacte um administrador."))
                    .build();
        }
        User u = userBean.findByUsername(username);
        if (u == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("User not found"))
                    .build();
        }

        if (!isAdmin && (dto.getAvatarUrl() == null || dto.getAvatarUrl().isBlank())) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("avatarUrl e obrigatorio. Use /users/me/avatar para atualizar a foto."))
                    .build();
        }

        String name = dto.getName() != null ? dto.getName() : u.getName();
        String email = dto.getEmail() != null ? dto.getEmail() : u.getEmail();
        String avatarUrl = dto.getAvatarUrl() != null ? dto.getAvatarUrl() : u.getAvatarUrl();

        userBean.update(u.getId(), name, email, u.getRole(), u.isActive(), avatarUrl);
        User updated = userBean.findByUsername(username);
        if (dto.getAvatarUrl() != null && !dto.getAvatarUrl().equals(u.getAvatarUrl())) {
            notifyAvatarUpdated(updated);
        }
        return Response.ok(UserDTO.fromEntity(updated)).build();
    }

    @PUT
    @Path("/me/avatar")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @Transactional
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Upload current user avatar",
            description = "Uploads a new avatar image for the authenticated user.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.MULTIPART_FORM_DATA,
                            schema = @Schema(implementation = AvatarUploadRequest.class)
                    )
            ),
            responses = {
                    @ApiResponse(responseCode = "200", description = "Avatar updated",
                            content = @Content(schema = @Schema(implementation = UserDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid file",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "404", description = "User not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response uploadMyAvatar(
            @HeaderParam("Authorization") String authHeader,
            MultipartFormDataInput input
    ) throws Exception {
        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        User user = userBean.findByUsername(username);
        if (user == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("User not found"))
                    .build();
        }
        return handleAvatarUpload(user, username, input, false);
    }

    @PUT
    @Path("/me/password")
    @Transactional
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Change current user password",
            description = "Updates the authenticated user's password.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = PasswordChangeInput.class),
                            examples = @ExampleObject(value = "{ \"currentPassword\": \"oldPass\", \"newPassword\": \"newPass123\" }")
                    )
            ),
            responses = {
                    @ApiResponse(responseCode = "200", description = "Password updated",
                            content = @Content(schema = @Schema(implementation = SuccessResponseDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid password",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response changePassword(
            @HeaderParam("Authorization") String authHeader,
            PasswordChangeInput input
    ) {
        if (input == null || input.currentPassword == null || input.newPassword == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("currentPassword and newPassword are required"))
                    .build();
        }
        if (!PasswordPolicy.isStrongPassword(input.newPassword)) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO(PasswordPolicy.requirementsMessage()))
                    .build();
        }

        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        boolean updated = userBean.changePassword(username, input.currentPassword, input.newPassword);
        if (!updated) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Invalid current password"))
                    .build();
        }

        User user = userBean.findByUsername(username);
        if (user != null) {
            String email = user.getEmail();
            if (email != null && !email.isBlank()) {
                String subject = "Password atualizada";
                String body = String.format(
                        "A sua password foi atualizada com sucesso.%n%n" +
                        "Se nao foi voce, contacte o suporte."
                );
                emailQueueProducer.enqueue(new EmailMessage(email, subject, body));
            }
        }

        return Response.ok(new SuccessResponseDTO("Password updated successfully")).build();
    }

    @GET
    @Path("/{username}")
    @SecurityRequirement(name = "bearerAuth")
    @RolesAllowed({"ADMIN"})
    @Operation(
            summary = "Get user details",
            description = "Retrieves information about a user by username.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "User found",
                            content = @Content(mediaType = "application/json",
                                    schema = @Schema(implementation = UserDTO.class))),
                    @ApiResponse(responseCode = "404", description = "User not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "401", description = "Unauthorized",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response getUser(@Parameter(description = "Username of the user") @PathParam("username") String username) {
        User u = userBean.findByUsername(username);
        if (u == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("User not found"))
                    .build();
        }
        return Response.ok(UserDTO.fromEntity(u)).build();
    }

    @POST
    @Transactional
    @SecurityRequirement(name = "bearerAuth")
    @RolesAllowed({"ADMIN"})
    @Operation(
            summary = "Create a new user",
            description = "Creates a new user with the provided information.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = UserDTO.class),
                            examples = @ExampleObject(value = "{ \"username\": \"john\", \"password\": \"pass123\", \"name\": \"John Doe\", \"email\": \"john@mail.com\", \"avatarUrl\": \"https://cdn.exemplo.pt/avatar.jpg\", \"role\": \"colaborador\", \"active\": true }")
                    )
            ),
            responses = {
                    @ApiResponse(responseCode = "201", description = "User created successfully",
                            content = @Content(schema = @Schema(implementation = UserDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid input data",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "409", description = "User already exists",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response createUser(UserDTO dto) {
        if (dto == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Request body is required"))
                    .build();
        }

        if (dto.getUsername() == null || dto.getUsername().isBlank()
                || dto.getRole() == null
                || dto.getEmail() == null || dto.getEmail().isBlank()
                || dto.getName() == null || dto.getName().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("username, name, email and role are required"))
                    .build();
        }

        if (userBean.findByUsername(dto.getUsername()) != null) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(new ErrorResponseDTO("Username ja existe"))
                    .build();
        }
        if (userBean.findByEmail(dto.getEmail()) != null) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(new ErrorResponseDTO("Email ja esta em uso"))
                    .build();
        }

        try {
            RoleEnum roleEnum = RoleEnum.fromValue(dto.getRole().getValue());
            Boolean activeInput = dto.getActive();
            boolean active = activeInput != null ? activeInput : false;
            String password = dto.getPassword();
            if (password == null || password.isBlank()) {
                password = PasswordPolicy.generateTemporaryPassword();
            } else if (!PasswordPolicy.isStrongPassword(password)) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(new ErrorResponseDTO(PasswordPolicy.requirementsMessage()))
                        .build();
            }
            User created = userBean.create(dto.getUsername(), password, dto.getName(), dto.getEmail(), roleEnum, active, dto.getAvatarUrl());
            UriBuilder builder = uriInfo.getAbsolutePathBuilder().path(dto.getUsername());
            if (created != null && created.getEmail() != null && !created.getEmail().isBlank()) {
                String token = userBean.generateResetToken(created);
                String resetLink = PasswordResetLinkBuilder.build(token);
                String subject = "Defina a sua password";
                String body = String.format(
                        "Conta criada por um administrador.%n%n" +
                        "Altere a sua password para poder aceder a plataforma:%n%s%n%n" +
                        "Se nao reconhece este pedido, ignore este email.",
                        resetLink
                );
                emailQueueProducer.enqueue(new EmailMessage(created.getEmail(), subject, body));
            }
            return Response.created(builder.build()).entity(UserDTO.fromEntity(created)).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO(e.getMessage()))
                    .build();
        } catch (Exception e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new ErrorResponseDTO("Error creating user"))
                    .build();
        }
    }

    @PUT
    @Path("/{username}")
    @Transactional
    @SecurityRequirement(name = "bearerAuth")
    @RolesAllowed({"ADMIN"})
    @Operation(
            summary = "Update user",
            description = "Updates information of an existing user by username.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = UserDTO.class),
                            examples = @ExampleObject(value = "{ \"name\": \"John Updated\", \"email\": \"new@mail.com\", \"avatarUrl\": \"https://cdn.exemplo.pt/avatar.jpg\", \"active\": true }")
                    )
            ),
            responses = {
                    @ApiResponse(responseCode = "200", description = "User updated successfully",
                            content = @Content(schema = @Schema(implementation = UserDTO.class))),
                    @ApiResponse(responseCode = "404", description = "User not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid role or bad request",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "401", description = "Unauthorized",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response updateUser(
            @Parameter(description = "Username of the user") @PathParam("username") String username,
            UserDTO dto
    ) {
        return updateUserInternal(username, dto);
    }

    @PATCH
    @Path("/{username}")
    @Transactional
    @SecurityRequirement(name = "bearerAuth")
    @RolesAllowed({"ADMIN"})
    @Operation(
            summary = "Update user (partial)",
            description = "Updates information of an existing user by username.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = UserDTO.class),
                            examples = @ExampleObject(value = "{ \"name\": \"John Updated\", \"email\": \"new@mail.com\", \"avatarUrl\": \"https://cdn.exemplo.pt/avatar.jpg\", \"active\": true }")
                    )
            ),
            responses = {
                    @ApiResponse(responseCode = "200", description = "User updated successfully",
                            content = @Content(schema = @Schema(implementation = UserDTO.class))),
                    @ApiResponse(responseCode = "404", description = "User not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid role or bad request",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "401", description = "Unauthorized",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response patchUser(
            @Parameter(description = "Username of the user") @PathParam("username") String username,
            UserDTO dto
    ) {
        return updateUserInternal(username, dto);
    }

    private Response updateUserInternal(String username, UserDTO dto) {
        if (dto == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Request body is required"))
                    .build();
        }

        User u = userBean.findByUsername(username);
        if (u == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("User not found"))
                    .build();
        }

        String name = dto.getName() != null ? dto.getName() : u.getName();
        String email = dto.getEmail() != null ? dto.getEmail() : u.getEmail();
        RoleEnum roleEnum = u.getRole();
        String avatarUrl = dto.getAvatarUrl() != null ? dto.getAvatarUrl() : u.getAvatarUrl();

        if (dto.getRole() != null) {
            try {
                roleEnum = RoleEnum.fromValue(dto.getRole().getValue());
            } catch (IllegalArgumentException e) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(new ErrorResponseDTO(e.getMessage()))
                        .build();
            }
        }

        Boolean activeInput = dto.getActive();
        boolean active = activeInput != null ? activeInput : u.isActive();

        if (dto.getPassword() != null) {
            if (dto.getPassword().isBlank()) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(new ErrorResponseDTO("Password cannot be blank"))
                        .build();
            }
            if (!PasswordPolicy.isStrongPassword(dto.getPassword())) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(new ErrorResponseDTO(PasswordPolicy.requirementsMessage()))
                        .build();
            }
            userBean.updatePassword(u.getId(), dto.getPassword());
        }

        userBean.update(u.getId(), name, email, roleEnum, active, avatarUrl);
        User updated = userBean.findByUsername(username);
        if (updated != null) {
            notifyAdminAccountUpdated(updated);
        }
        return Response.ok(UserDTO.fromEntity(updated)).build();
    }

    @DELETE
    @Path("/{username}")
    @Transactional
    @SecurityRequirement(name = "bearerAuth")
    @RolesAllowed({"ADMIN"})
    @Operation(
            summary = "Delete a user",
            description = "Deletes a user identified by username.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "User deleted successfully",
                            content = @Content(schema = @Schema(implementation = SuccessResponseDTO.class))),
                    @ApiResponse(responseCode = "404", description = "User not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "401", description = "Unauthorized",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response deleteUser(@Parameter(description = "Username of the user") @PathParam("username") String username) {
        User u = userBean.findByUsername(username);
        if (u == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("User not found"))
                    .build();
        }

        userBean.delete(u.getId());
        return Response.ok(new SuccessResponseDTO("User deleted successfully")).build();
    }

    public static class PasswordChangeInput {
        public String currentPassword;
        public String newPassword;
    }

    public static class AvatarUploadRequest {
        @Schema(type = "string", format = "binary")
        public String file;
    }

    private Response handleAvatarUpload(User user, String username, MultipartFormDataInput input, boolean adminUpdate) {
        InputPart filePart = MultipartHelper.getPart(input, "file");
        String fileName = MultipartHelper.getFileName(filePart);
        InputStream file;
        try {
            file = MultipartHelper.getFileStream(input, "file");
        } catch (Exception e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Erro ao ler o ficheiro enviado."))
                    .build();
        }

        if (file == null || fileName == null || fileName.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Avatar file is required"))
                    .build();
        }

        String contentType = filePart != null && filePart.getMediaType() != null
                ? filePart.getMediaType().toString()
                : MediaType.APPLICATION_OCTET_STREAM;
        String lowerName = fileName.toLowerCase();
        boolean isImage = contentType.startsWith("image/")
                || lowerName.endsWith(".png")
                || lowerName.endsWith(".jpg")
                || lowerName.endsWith(".jpeg")
                || lowerName.endsWith(".webp")
                || lowerName.endsWith(".gif");
        if (!isImage) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Foto invalida. Apenas imagens sao permitidas."))
                    .build();
        }

        try (InputStream avatarStream = file) {
            String storedFileName = userBean.storeAvatar(user, avatarStream, fileName);
            String avatarUrl = uriInfo.getBaseUriBuilder()
                    .path("users")
                    .path(username)
                    .path("avatar")
                    .path(storedFileName)
                    .build()
                    .toString();

            User updated = userBean.updateAvatar(user.getId(), avatarUrl);
            if (adminUpdate) {
                notifyAdminAccountUpdated(updated);
            } else {
                notifyAvatarUpdated(updated);
            }
            return Response.ok(UserDTO.fromEntity(updated)).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO(e.getMessage()))
                    .build();
        } catch (Exception e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new ErrorResponseDTO("Erro ao guardar a foto"))
                    .build();
        }
    }

    private void notifyAvatarUpdated(User user) {
        if (user == null) {
            return;
        }
        String email = user.getEmail();
        if (email == null || email.isBlank()) {
            return;
        }
        String subject = "Foto atualizada";
        String body = String.format(
                "A sua foto de perfil foi alterada.%n%n" +
                "Se nao foi voce, contacte um administrador."
        );
        emailQueueProducer.enqueue(new EmailMessage(email, subject, body));
    }

    private void notifyAdminAccountUpdated(User user) {
        if (user == null) {
            return;
        }
        String email = user.getEmail();
        if (email == null || email.isBlank()) {
            return;
        }
        String subject = "Conta alterada";
        String body = "Conta alterada por administrador.";
        emailQueueProducer.enqueue(new EmailMessage(email, subject, body));
    }
}
