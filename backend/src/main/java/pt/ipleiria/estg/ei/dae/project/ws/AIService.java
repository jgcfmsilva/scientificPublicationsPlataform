package pt.ipleiria.estg.ei.dae.project.ws;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.ejb.EJB;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import pt.ipleiria.estg.ei.dae.project.dtos.http.ErrorResponseDTO;
import pt.ipleiria.estg.ei.dae.project.dtos.http.SuccessResponseDTO;
import pt.ipleiria.estg.ei.dae.project.ejbs.AIBean;
import pt.ipleiria.estg.ei.dae.project.helpers.MultipartHelper;

import java.io.InputStream;
import java.util.Map;

import org.jboss.resteasy.plugins.providers.multipart.MultipartFormDataInput;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Path("/ai")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(
        name = "Artificial Intelligence",
        description = "Endpoints related to automatic summarization and critical analysis via AI (Tika + Ollama)."
)
@SecurityRequirement(name = "bearerAuth")
public class AIService {

    @EJB
    private AIBean aiBean;

    @POST
    @Path("/summarize/{id}")
    @Operation(
            summary = "Generate a summary for a publication",
            description = """
                Generates a concise, academic-style summary (in Portuguese) for an existing publication,
                using the text extracted from the associated file.
                """,
            responses = {
                    @ApiResponse(responseCode = "200", description = "Summary successfully generated.",
                            content = @Content(schema = @Schema(implementation = SuccessResponseDTO.class))),
                    @ApiResponse(responseCode = "404", description = "Publication not found.",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "500", description = "Error generating summary via AI.",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response summarizePublication(
            @Parameter(description = "ID of the publication to summarize.", required = true)
            @PathParam("id") Long id
    ) {
        try {
            SuccessResponseDTO result = aiBean.generateSummaryForPublication(id);
            return Response.ok(result).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO(e.getMessage()))
                    .build();
        } catch (Exception e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new ErrorResponseDTO("Error generating summary: " + e.getMessage()))
                    .build();
        }
    }

    @POST
    @Path("/summarize/text")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(
        summary = "Generate a summary from free text",
        description = "Submits arbitrary text as JSON and returns a concise academic summary in Portuguese. Optionally accepts a custom 'prompt' to guide the summarization style or focus.",
        requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                description = "JSON containing the raw text to summarize, and optionally a prompt.",
                required = true,
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(
                                example = """
                                {
                                "text": "Artificial Intelligence is increasingly applied in scientific data analysis...",
                                "prompt": "Resumir de forma académica e objetiva, destacando desafios éticos."
                                }
                                """
                        )
                )
        ),
        responses = {
                @ApiResponse(
                        responseCode = "200",
                        description = "Summary successfully generated.",
                        content = @Content(schema = @Schema(implementation = SuccessResponseDTO.class))
                ),
                @ApiResponse(
                        responseCode = "400",
                        description = "Invalid or missing text field.",
                        content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))
                ),
                @ApiResponse(
                        responseCode = "500",
                        description = "Error summarizing text.",
                        content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))
                )
        }
    )
    public Response summarizeText(
        @Parameter(description = "JSON object containing the text to summarize, and optionally a prompt.", required = true)
        Map<String, String> body
    ) {
        try {
                if (body == null || !body.containsKey("text") || body.get("text").isBlank()) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(new ErrorResponseDTO("Missing 'text' field in request body."))
                        .build();
                }

                if (!body.containsKey("prompt") || body.get("prompt").isBlank()) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(new ErrorResponseDTO("Missing 'prompt' field in request body."))
                        .build();
                }

                String text = body.get("text");
                String prompt = body.getOrDefault("prompt", "Resumir de forma académica e concisa em português de portugal");

                String summary = aiBean.generateSummaryFromTextWithPrompt(text, prompt);

                return Response.ok(new SuccessResponseDTO(summary)).build();

        } catch (Exception e) {
                return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                        .entity(new ErrorResponseDTO("Error summarizing text: " + e.getMessage()))
                        .build();
        }
    }

    @POST
    @Path("/analyze/{id}")
    @Operation(
            summary = "Generate a critical analysis of a publication",
            description = """
                Produces an academic critical analysis for the given publication,
                identifying strengths, weaknesses, scientific relevance, and possible improvements.
                """,
            responses = {
                    @ApiResponse(responseCode = "200", description = "Critical analysis successfully generated.",
                            content = @Content(schema = @Schema(implementation = SuccessResponseDTO.class))),
                    @ApiResponse(responseCode = "404", description = "Publication not found.",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "500", description = "Error generating critical analysis via AI.",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response analyzePublication(
            @Parameter(description = "ID of the publication to analyze.", required = true)
            @PathParam("id") Long id
    ) {
        try {
            String analysis = aiBean.generateCriticalAnalysis(id);
            return Response.ok(new SuccessResponseDTO(analysis)).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO(e.getMessage()))
                    .build();
        } catch (Exception e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new ErrorResponseDTO("Error generating critical analysis: " + e.getMessage()))
                    .build();
        }
    }

    @POST
    @Path("/extract-text")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @Produces(MediaType.APPLICATION_JSON)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Extract raw text from a PDF",
            description = "Extracts and returns plain text content from an uploaded PDF file using Apache Tika.",
            requestBody = @RequestBody(
                    required = true,
                    content = @Content(
                        mediaType = MediaType.MULTIPART_FORM_DATA,
                        schema = @Schema(
                                description = "PDF file upload",
                                type = "object",
                                 requiredProperties = {"file"},
                                example = "{ 'file': '<PDF binary data>' }"
                        )
                    )
            ),
            responses = {
                    @ApiResponse(responseCode = "200", description = "Text successfully extracted.",
                            content = @Content(schema = @Schema(type = "string"))),
                    @ApiResponse(responseCode = "400", description = "Missing or invalid file.",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
                    @ApiResponse(responseCode = "500", description = "Error extracting text.",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response extractText(
            MultipartFormDataInput input
    ) throws Exception {
        try {
                InputStream file = MultipartHelper.getFileStream(input, "file");

                if (file == null) {
                        throw new IllegalArgumentException("File is required.");
                }

                String raw = aiBean.extractText(file);

                if (raw == null || raw.isEmpty()) {
                        throw new IllegalArgumentException("No readable text found in file (possibly scanned PDF)");
                }

                ObjectMapper mapper = new ObjectMapper();
                JsonNode root = mapper.readTree(raw);
                JsonNode contentNode = root.get("X-TIKA:content");

                if (contentNode == null || contentNode.isNull()) {
                        throw new IllegalArgumentException("No 'X-TIKA:content' found in Tika output for file");
                }

                String content = contentNode.asText();
                content = content
                        .replace("\\n", "\n")
                        .replace("\\t", "\t")
                        .replace("\\r", "")
                        .trim();

                String cleaned = content.replaceAll("[\\n\\r\\s]+", "");
                boolean hasReadableChars = cleaned.matches(".*[A-Za-zÀ-ÿ0-9].*");

                if (!hasReadableChars) {
                        throw new IllegalArgumentException("File appears to have no readable characters (image-only PDF)");
                }

                return Response.ok(Map.of("text", content)).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO(e.getMessage()))
                    .build();
        } catch (Exception e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new ErrorResponseDTO("Error extracting text: " + e.getMessage()))
                    .build();
        }
    }

    @GET
    @Path("/status")
    @Operation(
            summary = "Check AI service status",
            description = "Returns the current operational status of the Tika and Ollama containers.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Status retrieved successfully.",
                            content = @Content(schema = @Schema(example = """
                                {
                                  "tika": "online",
                                  "ollama": "online",
                                  "model": "llama3.1",
                                  "uptime": "2h 13m"
                                }
                            """))),
                    @ApiResponse(responseCode = "500", description = "Error checking service status.",
                            content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
            }
    )
    public Response checkStatus() {
        try {
            Map<String, Object> status = aiBean.checkStatus();
            return Response.ok(status).build();
        } catch (Exception e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(new ErrorResponseDTO("Error checking AI status: " + e.getMessage()))
                    .build();
        }
    }
}
