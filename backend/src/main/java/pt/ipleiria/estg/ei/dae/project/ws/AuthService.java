package pt.ipleiria.estg.ei.dae.project.ws;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import jakarta.json.JsonObject;
import org.mindrot.jbcrypt.BCrypt;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

import pt.ipleiria.estg.ei.dae.project.dtos.AuthDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.http.ErrorResponseDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.http.SuccessResponseDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.UserDTO;
import pt.ipleiria.estg.ei.dae.project.ejbs.UserBean;
import pt.ipleiria.estg.ei.dae.project.entities.User;
import pt.ipleiria.estg.ei.dae.project.enums.RoleEnum;
import pt.ipleiria.estg.ei.dae.project.providers.JwtToken;
import pt.ipleiria.estg.ei.dae.project.messaging.EmailQueueProducer;
import pt.ipleiria.estg.ei.dae.project.messaging.EmailMessage;
import pt.ipleiria.estg.ei.dae.project.utils.PasswordPolicy;
import pt.ipleiria.estg.ei.dae.project.security.RolesAllowed;
import pt.ipleiria.estg.ei.dae.project.ejbs.UserActivityBean;

import pt.ipleiria.estg.ei.dae.project.utils.PasswordResetLinkBuilder;

import java.time.LocalDateTime;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Authentication", description = "Endpoints for user authentication and JWT management")
@ApiResponses(value = {
        @ApiResponse(responseCode = "500", description = "Internal server error",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
public class AuthService {

    @PersistenceContext
    private EntityManager em;

    @Context
    private UriInfo uriInfo;

    @Inject
    private JwtToken jwtToken;

    @Inject
    private UserBean userBean;

    @Inject
    private EmailQueueProducer emailQueueProducer;

    @Inject
    private UserActivityBean userActivityBean;

    @POST
    @Path("/login")
    @jakarta.annotation.security.PermitAll
    @Operation(
            summary = "Authenticate user and obtain a JWT token",
            description = "Authenticates a user using username and password. Returns a JWT on success.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = AuthDTO.LoginRequest.class),
                            examples = {
                                    @ExampleObject(name = "LoginExample", value = "{ \"username\": \"john\", \"password\": \"password123\" }")
                            }
                    )
            ),
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Login successful",
                            content = @Content(schema = @Schema(implementation = AuthDTO.TokenResponse.class))
                    ),
                    @ApiResponse(
                            responseCode = "401",
                            description = "Invalid credentials",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))
                    ),
                    @ApiResponse(
                            responseCode = "403",
                            description = "Password reset required",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))
                    )
            }
    )
    public Response login(AuthDTO.LoginRequest req) {
        if (req == null || req.getUsername() == null || req.getPassword() == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponseDTO("Credenciais invalidas"))
                    .build();
        }
        User user = userBean.findByUsername(req.getUsername());
        if (user == null) {
            user = userBean.findByEmail(req.getUsername());
        }
        if (user == null || !user.isActive() || !BCrypt.checkpw(req.getPassword(), user.getPassword())) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponseDTO("Credenciais invalidas"))
                    .build();
        }

        if (user.isMustChangePassword()) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(new ErrorResponseDTO("Conta criada por um administrador. Defina a sua password para aceder a plataforma."))
                    .build();
        }

        String token = jwtToken.generateToken(user.getUsername(), user.getRole().getValue());
        AuthDTO.TokenResponse response = new AuthDTO.TokenResponse(
                token,
                user.getRole(),
                user.getUsername()
        );
        logAuthActivity(user, "Login");
        return Response.ok(response).build();
    }

    @POST
    @Path("/register")
    @Transactional
    @SecurityRequirement(name = "bearerAuth")
    @RolesAllowed({"ADMIN"})
    @Operation(
            summary = "Register a new user",
            description = "Registers a new user with default role COLABORADOR (admin only).",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = AuthDTO.RegisterRequest.class),
                            examples = {
                                    @ExampleObject(value = "{ \"username\": \"john\", \"password\": \"pass123\", \"name\": \"John Doe\", \"email\": \"john@mail.com\" }")
                            }
                    )
            ),
            responses = {
                    @ApiResponse(
                            responseCode = "201",
                            description = "User registered successfully",
                            content = @Content(schema = @Schema(implementation = SuccessResponseDTO.class))
                    ),
                    @ApiResponse(
                            responseCode = "409",
                            description = "Username already exists",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))
                    ),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Invalid registration data",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))
                    )
            }
    )
    public Response register(AuthDTO.RegisterRequest req) {
        boolean exists = !em.createNamedQuery("User.findByUsername", User.class)
                .setParameter("username", req.getUsername())
                .getResultList().isEmpty();

        if (exists) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(new ErrorResponseDTO("Username already exists"))
                    .build();
        }
        boolean emailExists = !em.createNamedQuery("User.findByEmail", User.class)
                .setParameter("email", req.getEmail())
                .getResultList().isEmpty();
        if (emailExists) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(new ErrorResponseDTO("Email ja esta em uso"))
                    .build();
        }

        if (req.getPassword() == null || req.getPassword().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Password is required"))
                    .build();
        }
        if (!PasswordPolicy.isStrongPassword(req.getPassword())) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO(PasswordPolicy.requirementsMessage()))
                    .build();
        }

        String hashed = BCrypt.hashpw(req.getPassword(), BCrypt.gensalt());
        User user = new User(req.getUsername(), hashed, req.getName(), req.getEmail(), RoleEnum.COLABORADOR, true);
        em.persist(user);

        UriBuilder builder = uriInfo.getAbsolutePathBuilder().path(req.getUsername());
        return Response.created(builder.build())
                .entity(new SuccessResponseDTO("User created"))
                .build();
    }

    @GET
    @Path("/validate")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Validate JWT token",
            description = "Checks if a JWT token is still valid and returns the user data.",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Token is valid",
                            content = @Content(schema = @Schema(implementation = UserDTO.class))
                    ),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Missing token",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))
                    ),
                    @ApiResponse(
                            responseCode = "401",
                            description = "Invalid or expired token",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "User not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))
                    )
            }
    )
    public Response validateToken(
            @Parameter(description = "Authorization header containing JWT", required = true)
            @HeaderParam("Authorization") String authHeader,
            @Context SecurityContext securityContext
    ) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Missing token"))
                    .build();
        }

        String token = authHeader.substring("Bearer ".length()).trim();
        if (jwtToken.isTokenInvalid(token)) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponseDTO("Invalid token"))
                    .build();
        }

        String username = jwtToken.getUsername(token);
        User user = userBean.findByUsername(username);
        if (user == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("User not found"))
                    .build();
        }

        return Response.ok(UserDTO.fromEntity(user)).build();
    }

    @POST
    @Path("/forgot-password")
    @jakarta.annotation.security.PermitAll
    @Operation(
        summary = "Request password reset",
        description = "Generates a password reset token and queues an email with the reset link.",
        requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(
                schema = @Schema(example = "{ \"email\": \"user@mail.com\" }")
            )
        ),
        responses = {
            @ApiResponse(responseCode = "200", description = "Reset token generated and sent",
                content = @Content(schema = @Schema(implementation = SuccessResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "User not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response forgotPassword(JsonObject request) {
        String email = request.getString("email", null);
        if (email == null || email.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Email is required"))
                    .build();
        }

        User user = userBean.findByEmail(email);

        if (user == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("User not found"))
                    .build();
        }

        String token = userBean.generateResetToken(user);
        if (token == null) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new ErrorResponseDTO("Failed to generate reset token"))
                    .build();
        }

        String resetLink = PasswordResetLinkBuilder.build(token);
        String subject = "Recuperacao de password";
        String body = String.format(
                "Recebemos um pedido para repor a sua password.%n%n" +
                "Use o link abaixo para criar uma nova password:%n%s%n%n" +
                "Se nao foi voce, ignore este email.",
                resetLink
        );

        emailQueueProducer.enqueue(new EmailMessage(user.getEmail(), subject, body));
        return Response.ok(new SuccessResponseDTO("Email enviado com instrucoes")).build();
    }

    @POST
    @Path("/reset-password")
    @jakarta.annotation.security.PermitAll
    @Operation(
        summary = "Reset password using token",
        description = "Resets the user's password using a valid reset token.",
        requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(
                schema = @Schema(example = "{ \"token\": \"uuid-token\", \"newPassword\": \"newPass123\" }")
            )
        ),
        responses = {
            @ApiResponse(responseCode = "200", description = "Password reset successful",
                content = @Content(schema = @Schema(implementation = SuccessResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Invalid token or password",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response resetPassword(JsonObject request) {
        String token = request.getString("token", null);
        String newPassword = request.getString("newPassword", null);

        if (token == null || newPassword == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Token and newPassword are required"))
                    .build();
        }
        if (!PasswordPolicy.isStrongPassword(newPassword)) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO(PasswordPolicy.requirementsMessage()))
                    .build();
        }

        User user = userBean.resetPassword(token, newPassword);
        if (user == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Invalid or expired token"))
                    .build();
        }

        String email = user.getEmail();
        if (email != null && !email.isBlank()) {
            String subject = "Password atualizada";
            String body = String.format(
                    "A sua password foi atualizada com sucesso.%n%n" +
                    "Se nao foi voce, contacte o suporte."
            );
            emailQueueProducer.enqueue(new EmailMessage(email, subject, body));
        }

        logAuthActivity(user, "mudou de password");
        return Response.ok(new SuccessResponseDTO("Password updated successfully")).build();
    }

    @POST
    @Path("/reset-password/validate")
    @jakarta.annotation.security.PermitAll
    @Operation(
        summary = "Validate password reset token",
        description = "Checks whether a reset token exists and has not expired.",
        requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(
                schema = @Schema(example = "{ \"token\": \"uuid-token\" }")
            )
        ),
        responses = {
            @ApiResponse(responseCode = "200", description = "Token is valid",
                content = @Content(schema = @Schema(implementation = SuccessResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Missing token",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "401", description = "Invalid or expired token",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response validateResetToken(JsonObject request) {
        String token = request != null ? request.getString("token", null) : null;
        if (token == null || token.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Token is required"))
                    .build();
        }

        User tokenUser = userBean.findByValidResetToken(token);
        boolean valid = tokenUser != null;
        if (!valid) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponseDTO("Invalid or expired token"))
                    .build();
        }

        return Response.ok(new SuccessResponseDTO("Token is valid")).build();
    }

    private void logAuthActivity(User user, String description) {
        if (user == null || description == null || description.isBlank()) {
            return;
        }
        userActivityBean.create(user, description, LocalDateTime.now());
    }
}
