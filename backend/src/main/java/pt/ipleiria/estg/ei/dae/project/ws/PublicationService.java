package pt.ipleiria.estg.ei.dae.project.ws;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.inject.Inject;
import jakarta.persistence.EntityNotFoundException;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import pt.ipleiria.estg.ei.dae.project.dtos.PublicationDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.PublicationProcessDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.PublicationUpdateRequestDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.http.ErrorResponseDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.http.SuccessResponseDTO;
import pt.ipleiria.estg.ei.dae.project.ejbs.PublicationBean;
import pt.ipleiria.estg.ei.dae.project.ejbs.PublicationProcessBean;
import pt.ipleiria.estg.ei.dae.project.entities.Publication;
import pt.ipleiria.estg.ei.dae.project.entities.PublicationProcess;
import pt.ipleiria.estg.ei.dae.project.enums.PublicationStatus;
import pt.ipleiria.estg.ei.dae.project.enums.RoleEnum;
import pt.ipleiria.estg.ei.dae.project.helpers.MultipartHelper;
import pt.ipleiria.estg.ei.dae.project.providers.JwtToken;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import org.jboss.resteasy.plugins.providers.multipart.InputPart;
import org.jboss.resteasy.plugins.providers.multipart.MultipartFormDataInput;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@Path("/publications")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Publications", description = "Operations related to scientific publications (file or text-based)")
@ApiResponses({
        @ApiResponse(responseCode = "500", description = "Internal server error",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT token",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions",
            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
public class PublicationService {
    Logger logger = Logger.getLogger(PublicationService.class.getName());

    @Inject
    private PublicationBean publicationBean;

    @Inject
    private PublicationProcessBean processBean;

    @Inject
    private JwtToken jwtToken;

    @Context
    private UriInfo uriInfo;

    @GET
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "List all publications",
        description = """
            Returns all publications according to the user's role.
            - Collaborators see only visible publications.
            - Responsáveis and Admins see all publications.
            Allows filtering by title, author, tag, scientific area, date range, and sorting by rating, comments, or ratings.
        """,
        responses = {
            @ApiResponse(responseCode = "200", description = "Publications retrieved successfully",
                content = @Content(array = @ArraySchema(schema = @Schema(implementation = PublicationDTO.class)))),
            @ApiResponse(responseCode = "400", description = "Invalid filter parameters",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        }
    )
    public Response getPublications(
        @QueryParam("title") String title,
        @QueryParam("author") String author,
        @QueryParam("tag") String tag,
        @QueryParam("scientificArea") String scientificArea,
        @QueryParam("status") String status,
        @QueryParam("startDate") String startDate,
        @QueryParam("endDate") String endDate,
        @QueryParam("filterBy") String filterBy,
        @QueryParam("min") Double min,
        @QueryParam("max") Double max,
        @QueryParam("orderBy") String orderBy,
        @QueryParam("orderDir") String orderDir,
        @QueryParam("page") Integer page,
        @QueryParam("pageSize") Integer pageSize,
        @HeaderParam("Authorization") String authHeader
    ) {
        try {
            String token = authHeader.substring("Bearer ".length()).trim();
            String roleString = jwtToken.getRole(token);
            String usernameString = jwtToken.getUsername(token);
            
            if (roleString == null || !RoleEnum.isValidRole(roleString)) {
                throw new IllegalArgumentException("Invalid user role in token.");
            }

            List<Publication> results = publicationBean.searchPublications(
                title, author, tag, scientificArea, status, startDate, endDate,
                usernameString, roleString,
                filterBy, min, max,
                orderBy, orderDir,
                page, pageSize
            ); 
            
            RoleEnum role = RoleEnum.valueOf(roleString.toUpperCase());

            List<PublicationDTO> dtos = results.stream()
                    .map(p -> new PublicationDTO(p, publicationBean.averageRating(p.getId()), role))
                    .collect(Collectors.toList());

            return Response.ok(dtos).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Error fetching publications: " + e.getMessage()))
                    .build();
        } catch (Exception e) {
            logger.severe("Error fetching publications: " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new ErrorResponseDTO("Error fetching publications."))
                    .build();
        }
    }

    @GET
    @Path("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "Get publication details by ID",
        responses = {
            @ApiResponse(responseCode = "200", description = "Publication found",
                content = @Content(schema = @Schema(implementation = PublicationDTO.class))),
            @ApiResponse(responseCode = "404", description = "Publication not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response getPublication(@PathParam("id") Long id, @HeaderParam("Authorization") String authHeader) {
        String token = authHeader.substring("Bearer ".length()).trim();
        RoleEnum role = RoleEnum.valueOf(jwtToken.getRole(token).toUpperCase());
        String username = jwtToken.getUsername(token);
        
        Publication pub = publicationBean.find(id);
        if (pub == null) {
            throw new EntityNotFoundException("Publication not found.");
        }
        if (role == RoleEnum.COLABORADOR) {
            boolean isOwner = pub.getCreatedBy() != null && pub.getCreatedBy().getUsername().equals(username);
            boolean canView = pub.isVisible() && pub.getStatus() == pt.ipleiria.estg.ei.dae.project.enums.PublicationStatus.ACTIVE;
            if (!isOwner && !canView) {
                return Response.status(Response.Status.FORBIDDEN)
                        .entity(new ErrorResponseDTO("You do not have permission to view this publication."))
                        .build();
            }
        }

        PublicationDTO dto = new PublicationDTO(pub, publicationBean.averageRating(pub.getId()), role);
        
        return Response.ok(dto).build();
    }

    @GET
    @Path("/{id}/file")
    @Produces(MediaType.APPLICATION_OCTET_STREAM)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "Download publication file",
        description = "Streams the publication file (PDF) to the client.",
        responses = {
            @ApiResponse(responseCode = "200", description = "File retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Publication or file not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response getPublicationFile(
            @PathParam("id") Long id,
            @HeaderParam("Authorization") String authHeader
    ) {
        String token = authHeader.substring("Bearer ".length()).trim();
        RoleEnum role = RoleEnum.valueOf(jwtToken.getRole(token).toUpperCase());
        String username = jwtToken.getUsername(token);

        Publication pub = publicationBean.find(id);
        if (pub == null) {
            throw new EntityNotFoundException("Publication not found.");
        }

        if (role == RoleEnum.COLABORADOR && !pub.isVisible()) {
            if (pub.getCreatedBy() == null || !pub.getCreatedBy().getUsername().equals(username)) {
                return Response.status(Response.Status.FORBIDDEN)
                        .entity(new ErrorResponseDTO("You do not have permission to view this file."))
                        .build();
            }
        }

        if (pub.getFilePath() == null || pub.getFilePath().isBlank()) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Publication file not found."))
                    .build();
        }

        java.nio.file.Path filePath = Paths.get(pub.getFilePath());
        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO("Publication file not found."))
                    .build();
        }

        String fileName = filePath.getFileName().toString();
        String contentType = pub.getFileType() != null && !pub.getFileType().isBlank()
                ? pub.getFileType()
                : MediaType.APPLICATION_OCTET_STREAM;

        StreamingOutput stream = output -> {
            try (InputStream input = Files.newInputStream(filePath)) {
                input.transferTo(output);
            }
        };

        return Response.ok(stream)
                .type(contentType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + fileName + "\"")
                .build();
    }

    @POST
    @Path("/upload")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "Upload a new publication file",
        description = "Uploads a PDF or ZIP publication file. For PDFs, the AI will generate a summary and tags automatically.",
        requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(
                mediaType = MediaType.MULTIPART_FORM_DATA,
                schema = @Schema(
                    description = "Multipart form with title, scientific_area and file fields"
                )
            )
        ),
        responses = {
            @ApiResponse(responseCode = "201", description = "Publication created successfully",
                content = @Content(schema = @Schema(implementation = PublicationDTO.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request or missing file",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        }
    )
    public Response uploadPublication(
            MultipartFormDataInput input,
            @HeaderParam("Authorization") String authHeader
    ) throws Exception {
        String title = MultipartHelper.getTextField(input, "title");
        String scientificArea = MultipartHelper.getTextField(input, "scientificArea"); // corrigido para camelCase
        InputPart filePart = MultipartHelper.getPart(input, "file");
        InputStream file = MultipartHelper.getFileStream(input, "file");
        String fileName = MultipartHelper.getFileName(filePart);

        if (file == null || fileName == null || fileName.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("File and filename are required."))
                    .build();
        }
        String contentType = filePart != null && filePart.getMediaType() != null
                ? filePart.getMediaType().toString()
                : MediaType.APPLICATION_OCTET_STREAM;
        String lowerName = fileName.toLowerCase();
        boolean isPdf = lowerName.endsWith(".pdf") || contentType.contains("pdf");
        boolean isZip = lowerName.endsWith(".zip") || contentType.contains("zip");
        if (!isPdf && !isZip) {
            throw new IllegalArgumentException("Only PDF or ZIP files are allowed.");
        }
        String normalizedType = isPdf ? "application/pdf" : "application/zip";

        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        RoleEnum role = RoleEnum.valueOf(jwtToken.getRole(token).toUpperCase());

        Publication pub = publicationBean.createPublicationFromFile(
            title, file, fileName,
            normalizedType,
            scientificArea,
            username,
            isPdf
        );

        PublicationDTO dto = new PublicationDTO(pub, 0, role);
        UriBuilder builder = uriInfo.getAbsolutePathBuilder().path(pub.getId().toString());
        
        return Response.created(builder.build()).entity(dto).build();
    }

    @POST
    @Path("/text")
    @Consumes(MediaType.APPLICATION_JSON)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "Create a new text-based publication",
        description = "Creates a publication from raw text (AI generates abstract and tags).",
        requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = PublicationTextRequest.class))
        ),
        responses = {
            @ApiResponse(responseCode = "201", description = "Publication created successfully",
                content = @Content(schema = @Schema(implementation = PublicationDTO.class))),
            @ApiResponse(responseCode = "400", description = "Invalid or missing content fields",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response createPublicationFromText(
            @HeaderParam("Authorization") String authHeader,
            PublicationTextRequest request
    ) {
        String token = authHeader.substring("Bearer ".length()).trim();
        RoleEnum role = RoleEnum.valueOf(jwtToken.getRole(token).toUpperCase());

        String username = jwtToken.getUsername(token);
        Publication pub = publicationBean.createPublicationFromText(
                request.getTitle(), request.getContent(), request.getScientificArea(), username
        );

        PublicationDTO dto = new PublicationDTO(pub, 0, role);
        UriBuilder builder = uriInfo.getAbsolutePathBuilder().path(pub.getId().toString());
        
        return Response.created(builder.build()).entity(dto).build();
    }

    @GET
    @Path("/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "List my publications",
        description = "Returns publications created by the authenticated user."
    )
    public Response getMyPublications(@HeaderParam("Authorization") String authHeader) {
        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        RoleEnum role = RoleEnum.valueOf(jwtToken.getRole(token).toUpperCase());

        List<Publication> publications = publicationBean.findByCreator(username);
        List<PublicationDTO> dtos = publications.stream()
                .map(p -> new PublicationDTO(p, publicationBean.averageRating(p.getId()), role))
                .collect(Collectors.toList());

        return Response.ok(dtos).build();
    }

    @PUT
    @Path("/{id}/file")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "Update a publication and replace its file",
        description = "Updates publication fields and replaces the file when the publication is file-based.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Publication updated successfully",
                content = @Content(schema = @Schema(implementation = PublicationDTO.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request or missing file",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Publication not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        }
    )
    public Response updatePublicationWithFile(
            @PathParam("id") Long id,
            MultipartFormDataInput input,
            @HeaderParam("Authorization") String authHeader
    ) throws Exception {
        InputPart filePart = MultipartHelper.getPart(input, "file");
        InputStream file = MultipartHelper.getFileStream(input, "file");
        String fileName = MultipartHelper.getFileName(filePart);

        PublicationUpdateRequestDTO request = new PublicationUpdateRequestDTO();
        String title = MultipartHelper.getTextField(input, "title");
        String abstractText = MultipartHelper.getTextField(input, "abstractText");
        String contentText = MultipartHelper.getTextField(input, "contentText");
        String scientificArea = MultipartHelper.getTextField(input, "scientificArea");
        String tagsRaw = MultipartHelper.getTextField(input, "tags");
        String statusRaw = MultipartHelper.getTextField(input, "status");
        String visibleRaw = MultipartHelper.getTextField(input, "visible");
        String showCommentsRaw = MultipartHelper.getTextField(input, "showComments");
        String showTagsRaw = MultipartHelper.getTextField(input, "showTags");
        String archivedRaw = MultipartHelper.getTextField(input, "archived");
        String submitRaw = MultipartHelper.getTextField(input, "submit");

        if (title != null) request.setTitle(title);
        if (abstractText != null) request.setAbstractText(abstractText);
        if (contentText != null) request.setContentText(contentText);
        if (scientificArea != null) request.setScientificArea(scientificArea);
        if (tagsRaw != null) request.setTags(parseTags(tagsRaw));

        PublicationStatus status = parseStatus(statusRaw);
        if (statusRaw != null && status == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Invalid status value."))
                    .build();
        }
        if (status != null) request.setStatus(status);

        Boolean visible = parseBoolean(visibleRaw);
        if (visible != null) request.setVisible(visible);
        Boolean showComments = parseBoolean(showCommentsRaw);
        if (showComments != null) request.setShowComments(showComments);
        Boolean showTags = parseBoolean(showTagsRaw);
        if (showTags != null) request.setShowTags(showTags);
        Boolean archived = parseBoolean(archivedRaw);
        if (archived != null) request.setArchived(archived);
        Boolean submit = parseBoolean(submitRaw);
        if (submit != null) request.setSubmit(submit);

        String token = authHeader.substring("Bearer ".length()).trim();
        RoleEnum role = RoleEnum.valueOf(jwtToken.getRole(token).toUpperCase());
        String username = jwtToken.getUsername(token);

        if (file == null || fileName == null || fileName.isBlank()) {
            Publication updated = publicationBean.updatePublication(id, username, role, request);
            PublicationDTO updatedDTO = new PublicationDTO(updated, publicationBean.averageRating(updated.getId()), role);
            return Response.ok(updatedDTO).build();
        }

        String contentType = filePart != null && filePart.getMediaType() != null
                ? filePart.getMediaType().toString()
                : MediaType.APPLICATION_OCTET_STREAM;
        String lowerName = fileName.toLowerCase();
        boolean isPdf = lowerName.endsWith(".pdf") || contentType.contains("pdf");
        boolean isZip = lowerName.endsWith(".zip") || contentType.contains("zip");
        if (!isPdf && !isZip) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Only PDF or ZIP files are allowed."))
                    .build();
        }
        String normalizedType = isPdf ? "application/pdf" : "application/zip";

        Publication updated = publicationBean.updatePublicationWithFile(
                id, username, role, request, file, fileName, normalizedType
        );
        PublicationDTO updatedDTO = new PublicationDTO(updated, publicationBean.averageRating(updated.getId()), role);

        return Response.ok(updatedDTO).build();
    }

    @PUT
    @Path("/{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "Updates one or more publication fields dynamically.\r\n" +
                        "        Admins and Responsável can update visibility, status, and moderation flags.\r\n" +
                        "        Authors can update title, abstract, contentText, tags, and scientific area.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Publication updated successfully",
                content = @Content(schema = @Schema(implementation = PublicationDTO.class))),
            @ApiResponse(responseCode = "404", description = "Publication not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "409", description = "Conflict updating publication",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response updatePublication(
            @PathParam("id") Long id,
            PublicationUpdateRequestDTO request,
            @HeaderParam("Authorization") String authHeader
    ) {
        String token = authHeader.substring("Bearer ".length()).trim();
        RoleEnum role = RoleEnum.valueOf(jwtToken.getRole(token).toUpperCase());
        String username = jwtToken.getUsername(token);

        Publication updated = publicationBean.updatePublication(id, username, role, request);

        PublicationDTO updatedDTO = new PublicationDTO(updated, publicationBean.averageRating(updated.getId()), role);
        
        return Response.ok(updatedDTO).build();
    }

    private PublicationStatus parseStatus(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return PublicationStatus.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private Boolean parseBoolean(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        if (trimmed.isEmpty()) return null;
        return Boolean.parseBoolean(trimmed);
    }

    private List<String> parseTags(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        if (trimmed.isEmpty()) return List.of();
        if (trimmed.startsWith("[")) {
            try {
                ObjectMapper mapper = new ObjectMapper();
                return mapper.readValue(trimmed, new TypeReference<List<String>>() {});
            } catch (Exception ignored) {
                // Fallback to comma-separated parsing.
            }
        }
        return Arrays.stream(trimmed.split(","))
                .map(String::trim)
                .filter(tag -> !tag.isBlank())
                .collect(Collectors.toList());
    }

    @PUT
    @Path("/{id}/tags")
    @Consumes(MediaType.APPLICATION_JSON)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "Replace all tags in a publication",
        description = "Replaces the full tag list for a publication. Send an empty list to clear tags.",
        requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(array = @ArraySchema(schema = @Schema(example = "[\"Data Science\", \"Project X\"]")))
        )
    )
    public Response replaceTags(
            @PathParam("id") Long id,
            @HeaderParam("Authorization") String authHeader,
            List<String> tagNames
    ) {
        if (tagNames == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO("Tag list is required."))
                    .build();
        }

        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        RoleEnum role = RoleEnum.valueOf(jwtToken.getRole(token).toUpperCase());

        Set<String> tags = new LinkedHashSet<>(tagNames);
        Publication updated = publicationBean.replacePublicationTags(id, tags, username, role);
        PublicationDTO updatedDTO = new PublicationDTO(updated, publicationBean.averageRating(updated.getId()), role);

        return Response.ok(updatedDTO).build();
    }

    @DELETE
    @Path("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "Delete a publication (soft delete)",
        description = "Marks a publication as deleted (soft delete). The record remains in the database but is hidden.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Publication deleted successfully",
                content = @Content(schema = @Schema(implementation = SuccessResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Publication not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response deletePublication(
            @PathParam("id") Long id,
            @HeaderParam("Authorization") String authHeader
    ) {
        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        RoleEnum role = RoleEnum.valueOf(jwtToken.getRole(token).toUpperCase());
        Publication pub = publicationBean.find(id);
        if (pub == null) {
            throw new EntityNotFoundException("Publication not found.");
        }
        boolean canModerate = role == RoleEnum.ADMIN || role == RoleEnum.RESPONSAVEL;
        boolean isOwner = pub.getCreatedBy() != null && pub.getCreatedBy().getUsername().equals(username);
        if (!canModerate && !isOwner) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(new ErrorResponseDTO("You do not have permission to delete this publication."))
                    .build();
        }
        publicationBean.deletePublication(id, username);
        
        return Response.ok(new SuccessResponseDTO("Publication deleted successfully")).build();
    }

    @GET
    @Path("/{id}/processes")
    @Produces(MediaType.APPLICATION_JSON)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
        summary = "List approval processes for a publication",
        description = "Returns all approval processes linked to a publication. Only owners or moderators can view.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Processes retrieved successfully",
                content = @Content(array = @ArraySchema(schema = @Schema(implementation = PublicationProcessDTO.class)))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid token",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Publication not found",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
        }
    )
    public Response getPublicationProcesses(
            @PathParam("id") Long id,
            @HeaderParam("Authorization") String authHeader
    ) {
        Publication pub = publicationBean.find(id);
        if (pub == null)
            throw new EntityNotFoundException("Publication not found.");

        String token = authHeader.substring("Bearer ".length()).trim();
        String username = jwtToken.getUsername(token);
        RoleEnum role = RoleEnum.valueOf(jwtToken.getRole(token).toUpperCase());
        boolean canModerate = role == RoleEnum.ADMIN || role == RoleEnum.RESPONSAVEL;
        boolean isOwner = pub.getCreatedBy() != null && pub.getCreatedBy().getUsername().equals(username);
        if (!canModerate && !isOwner) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(new ErrorResponseDTO("You do not have permission to view these processes."))
                    .build();
        }

        List<PublicationProcess> processes = processBean.getProcessesForPublication(id);
        List<PublicationProcessDTO> dtos = processes.stream()
                .map(PublicationProcessDTO::fromEntity)
                .collect(java.util.stream.Collectors.toList());
            
        return Response.ok(dtos).build();
    }

    public static class PublicationTextRequest {
        private String title;
        private String content;

        @JsonProperty("scientific_area")
        private String scientificArea;

        public String getTitle() { return title; }
        public String getContent() { return content; }
        public String getScientificArea() { return scientificArea; }
    }
}
