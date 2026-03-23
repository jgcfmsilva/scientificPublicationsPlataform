package pt.ipleiria.estg.ei.dae.project.ws;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import pt.ipleiria.estg.ei.dae.project.dtos.RatingDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.http.ErrorResponseDTO;
import pt.ipleiria.estg.ei.dae.project.ejbs.RatingBean;
import pt.ipleiria.estg.ei.dae.project.ejbs.PublicationBean;
import pt.ipleiria.estg.ei.dae.project.ejbs.UserBean;
import pt.ipleiria.estg.ei.dae.project.entities.Publication;
import pt.ipleiria.estg.ei.dae.project.entities.Rating;
import pt.ipleiria.estg.ei.dae.project.entities.User;
import pt.ipleiria.estg.ei.dae.project.providers.JwtToken;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.logging.Logger;

@Path("/publications/{publicationId}/ratings")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Ratings", description = "Endpoints for managing publication ratings")
@ApiResponses({
        @ApiResponse(responseCode = "500", description = "Internal server error",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
public class RatingService {

    private static final Logger logger = Logger.getLogger(RatingService.class.getName());

    @Inject
    private RatingBean ratingBean;

    @Inject
    private PublicationBean publicationBean;

    @Inject
    private UserBean userBean;

    @Inject
    private JwtToken jwtToken;

    @POST
    @SecurityRequirement(name = "bearerAuth")
    @Transactional
    @RolesAllowed({"COLABORADOR", "RESPONSAVEL", "ADMIN"})
    @Operation(
            summary = "Rate a publication",
            description = "Adds or updates the current user's rating for a publication (1-5 stars).",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    description = "Numeric rating between 1 and 5",
                    content = @Content(schema = @Schema(implementation = RatingInput.class))
            ),
            responses = {
                    @ApiResponse(responseCode = "201", description = "Rating created successfully",
                            content = @Content(schema = @Schema(implementation = RatingDTO.class))),
                    @ApiResponse(responseCode = "200", description = "Rating updated successfully",
                            content = @Content(schema = @Schema(implementation = RatingDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid rating value",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "401", description = "Missing/invalid token",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "403", description = "Publication owner cannot rate",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "404", description = "Publication not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response ratePublication(
            @Parameter(description = "Identifier of the publication", required = true)
            @PathParam("publicationId") Long publicationId,

            @Parameter(description = "Bearer authentication token", required = true)
            @HeaderParam("Authorization") String authHeader,

            RatingInput input
    ) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            logger.warning("Missing/invalid Authorization header when rating publication (id=" + publicationId + ")");
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponseDTO("Missing or invalid Authorization header"))
                    .build();
        }

        if (input == null || input.value < 1 || input.value > 5) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Rating value must be between 1 and 5"))
                    .build();
        }

        Publication publication = publicationBean.find(publicationId);
        if (publication == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Publication not found"))
                    .build();
        }

        String token = authHeader.substring("Bearer ".length()).trim();

        final String username;
        try {
            username = jwtToken.getUsername(token);
        } catch (Exception e) {
            logger.warning("Invalid/expired token when rating publication (id=" + publicationId + "): " + e.getMessage());
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponseDTO("Invalid or expired token"))
                    .build();
        }

        User user = userBean.findByUsername(username);
        if (user == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("User not found"))
                    .build();
        }

        if (publication.getCreatedBy() != null
                && publication.getCreatedBy().getUsername().equals(user.getUsername())) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(new ErrorResponseDTO("Publication owner cannot rate their own publication"))
                    .build();
        }

        Optional<Rating> existingRating = ratingBean.findByUserAndPublication(user, publication);

        Rating rating;
        Response.Status status;

        if (existingRating.isPresent()) {
            rating = ratingBean.updateValue(existingRating.get(), input.value);
            status = Response.Status.OK;
        } else {
            rating = ratingBean.create(user, publication, input.value);
            status = Response.Status.CREATED;
        }

        return Response.status(status).entity(RatingDTO.fromEntity(rating)).build();
    }

    @GET
    @Path("/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Get my rating for a publication",
            description = "Returns the authenticated user's rating for a given publication, if any.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Rating retrieved successfully",
                            content = @Content(schema = @Schema(implementation = RatingDTO.class))),
                    @ApiResponse(responseCode = "404", description = "Publication or rating not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response getMyRating(
            @Parameter(description = "Identifier of the publication", required = true)
            @PathParam("publicationId") Long publicationId,
            @HeaderParam("Authorization") String authHeader
    ) {
        Publication publication = publicationBean.find(publicationId);
        if (publication == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Publication not found"))
                    .build();
        }

        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        User user = userBean.findByUsername(username);

        Optional<Rating> rating = ratingBean.findByUserAndPublication(user, publication);
        if (rating.isEmpty()) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Rating not found"))
                    .build();
        }

        return Response.ok(RatingDTO.fromEntity(rating.get())).build();
    }

    @DELETE
    @Path("/me")
    @SecurityRequirement(name = "bearerAuth")
    @Transactional
    @RolesAllowed({"COLABORADOR", "RESPONSAVEL", "ADMIN"})
    @Operation(
            summary = "Delete my rating for a publication",
            description = "Removes the authenticated user's rating for a given publication.",
            responses = {
                    @ApiResponse(responseCode = "204", description = "Rating removed successfully"),
                    @ApiResponse(responseCode = "401", description = "Missing/invalid token",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "404", description = "Publication or rating not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response deleteMyRating(
            @Parameter(description = "Identifier of the publication", required = true)
            @PathParam("publicationId") Long publicationId,
            @HeaderParam("Authorization") String authHeader
    ) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            logger.warning("Missing/invalid Authorization header when deleting rating (id=" + publicationId + ")");
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponseDTO("Missing or invalid Authorization header"))
                    .build();
        }

        Publication publication = publicationBean.find(publicationId);
        if (publication == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Publication not found"))
                    .build();
        }

        String token = authHeader.substring("Bearer ".length()).trim();
        final String username;
        try {
            username = jwtToken.getUsername(token);
        } catch (Exception e) {
            logger.warning("Invalid/expired token when deleting rating (id=" + publicationId + "): " + e.getMessage());
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponseDTO("Invalid or expired token"))
                    .build();
        }

        User user = userBean.findByUsername(username);
        if (user == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("User not found"))
                    .build();
        }

        Optional<Rating> rating = ratingBean.findByUserAndPublication(user, publication);
        if (rating.isEmpty()) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Rating not found"))
                    .build();
        }

        ratingBean.remove(rating.get());
        return Response.noContent().build();
    }

    @GET
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Get average rating for a publication",
            description = "Returns the average rating value (1-5) for a given publication.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Average rating retrieved",
                            content = @Content(schema = @Schema(implementation = AverageRatingResponse.class))),
                    @ApiResponse(responseCode = "404", description = "Publication not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response getAverageRating(
            @PathParam("publicationId") Long publicationId,
            @HeaderParam("Authorization") String authHeader
    ) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponseDTO("Missing or invalid Authorization header"))
                    .build();
        }

        String token = authHeader.substring("Bearer ".length()).trim();
        final String username;
        try {
            username = jwtToken.getUsername(token);
        } catch (Exception e) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorResponseDTO("Invalid or expired token"))
                    .build();
        }

        User user = userBean.findByUsername(username);
        if (user == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("User not found"))
                    .build();
        }

        Publication publication = publicationBean.find(publicationId);
        if (publication == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Publication not found"))
                    .build();
        }

        double avg = ratingBean.averageByPublication(publicationId);
        return Response.ok(new AverageRatingResponse(roundToTwoDecimals(avg))).build();
    }

    @Schema(description = "DTO representing the input rating from the user")
    public static class RatingInput {
        @Schema(description = "Rating between 1 and 5", example = "4", required = true)
        public int value;
    }

    @Schema(description = "DTO representing the average rating response")
    public static class AverageRatingResponse {
        @Schema(description = "Average rating value", example = "4.3")
        public double average;

        public AverageRatingResponse(double average) {
            this.average = average;
        }
    }

    private static double roundToTwoDecimals(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
