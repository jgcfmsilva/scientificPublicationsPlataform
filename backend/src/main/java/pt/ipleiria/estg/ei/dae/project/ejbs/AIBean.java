package pt.ipleiria.estg.ei.dae.project.ejbs;

import jakarta.ejb.Asynchronous;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import pt.ipleiria.estg.ei.dae.project.dtos.ai.OllamaClient;
import pt.ipleiria.estg.ei.dae.project.dtos.ai.TikaClient;
import pt.ipleiria.estg.ei.dae.project.dtos.http.SuccessResponseDTO;
import pt.ipleiria.estg.ei.dae.project.entities.Publication;
import pt.ipleiria.estg.ei.dae.project.entities.Tag;

import java.io.FileInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDateTime;
import java.util.*;
import java.util.logging.Logger;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Stateless
public class AIBean {

    private static final Logger logger = Logger.getLogger(AIBean.class.getName());

    @PersistenceContext
    private EntityManager em;

    @Inject
    private TagBean tagBean;

    @Inject
    private OllamaClient ollama;


    @Asynchronous
    public void generateSummaryForPublicationAsync(Long pubId) {
        try {
            generateSummaryForPublication(pubId);
        } catch (Exception e) {
            logger.warning("Async summary generation failed for publication ID " + pubId + ": " + e.getMessage());
        }
    }

    @Asynchronous
    public void generateSummaryFromTextAsync(Long pubId, String text) {
        try {
            logger.info("Generating async summary for publication ID " + pubId);
            String summary = generateSummaryFromText(text);

            Publication pub = em.find(Publication.class, pubId);
            if (pub != null) {
                em.refresh(pub);
                pub.setAbstractText(summary);
                pub.setUpdatedAt(LocalDateTime.now());
                em.merge(pub);
                logger.info("Async summary updated successfully for publication: " + pub.getTitle());
            } else {
                logger.warning("Publication not found while trying to save summary (ID " + pubId + ")");
            }
        } catch (Exception e) {
            logger.warning("Async summary generation failed for publication ID " + pubId + ": " + e.getMessage());
        }
    }

    public SuccessResponseDTO generateSummaryForPublication(Long pubId) {
        Publication pub = em.find(Publication.class, pubId);
        if (pub == null) {
            throw new IllegalArgumentException("Publication not found.");
        }

        try {
            logger.info("Generating AI summary for publication: " + pub.getTitle());

            String text = null;

            if (pub.getContentText() != null && !pub.getContentText().isBlank()) {
                text = pub.getContentText();
            } else if (pub.getFilePath() != null) {
                text = extractTextFromFile(pub.getFilePath());
            }

            if (text == null || text.isBlank()) {
                throw new RuntimeException("No readable content found (text or file).");
            }

            String summary = ollama.summarize(text);

            em.refresh(pub);
            pub.setAbstractText(summary);
            pub.setUpdatedAt(LocalDateTime.now());
            em.merge(pub);

            logger.info("AI summary generated successfully for publication: " + pub.getTitle());
            return new SuccessResponseDTO("Summary successfully generated.");
        } catch (Exception e) {
            pub.setAbstractText("Error generating summary by AI: " + e.getMessage());
            pub.setUpdatedAt(LocalDateTime.now());
            em.merge(pub);
            logger.warning("Error generating summary: " + e.getMessage());
            throw new RuntimeException("AI summary generation failed: " + e.getMessage());
        }
    }

    public String generateSummaryFromText(String text) throws Exception {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Text cannot be empty.");
        }

        logger.info("Generating summary from text with prompt via Ollama...");
        return ollama.summarize(text);
    }

    public String generateSummaryFromTextWithPrompt(String text, String prompt) throws Exception {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Text cannot be empty.");
        }

        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException("Prompt cannot be empty.");
        }

        logger.info("Generating summary from text with prompt via Ollama...");
        return ollama.summarizeWithPrompt(text, prompt);
    }

    private String extractTextFromFile(String filePath) throws Exception {
        try (FileInputStream in = new FileInputStream(filePath)) {
            String raw = TikaClient.extractText(in);

            if (raw == null || raw.isEmpty()) {
                logger.warning("No readable text found in file: " + filePath + " (possibly scanned PDF)");
                return null;
            }

            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(raw);
            JsonNode contentNode = root.get("X-TIKA:content");

            if (contentNode == null || contentNode.isNull()) {
                logger.warning("No 'X-TIKA:content' found in Tika output for file: " + filePath);
                return null;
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
                logger.warning("File appears to have no readable characters (image-only PDF): " + filePath);
                return null;
            }

            return content;
        } catch (Exception e) {
            logger.warning("Error extracting text from file " + filePath + ": " + e.getMessage());
            return null;
        }
    }

    public String generateCriticalAnalysis(Long pubId) throws Exception {
        Publication pub = em.find(Publication.class, pubId);
        if (pub == null) {
            throw new IllegalArgumentException("Publication not found.");
        }

        try (FileInputStream in = new FileInputStream(pub.getFilePath())) {
            String text = TikaClient.extractText(in);
            if (text == null || text.isBlank()) {
                throw new RuntimeException("No readable text found in the PDF.");
            }

            String prompt = """
                Perform a critical academic analysis of the following scientific text.
                Identify its main contributions, weaknesses, originality, and potential future research directions.
                Write the analysis in European Portuguese, in a formal academic tone.
                Text:
                """ + text;

            logger.info("Generating critical analysis for publication: " + pub.getTitle());
            String analysis = ollama.customPrompt(prompt);
            return analysis;
        }
    }

    public String extractText(InputStream file) throws Exception {
        String text = TikaClient.extractText(file);
        if (text == null || text.isBlank()) {
            throw new RuntimeException("No readable text found in the provided file.");
        }
        return text;
    }

    public Map<String, Object> checkStatus() {
        Map<String, Object> status = new LinkedHashMap<>();

        status.put("tika", checkTikaStatus());
        status.put("ollama", checkOllamaStatus());
        status.put("model", System.getenv().getOrDefault("LLM_MODEL", "mistral:7b"));
        status.put("timestamp", LocalDateTime.now().toString());

        logger.info("AI service status check executed successfully.");
        return status;
    }

    private String checkTikaStatus() {
        try {
            URL url = new URL(System.getenv().getOrDefault("TIKA_URL", "http://tika:9998"));
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(2000);
            int code = conn.getResponseCode();
            conn.disconnect();
            return code == 200 ? "online" : "offline (" + code + ")";
        } catch (Exception e) {
            return "offline (" + e.getMessage() + ")";
        }
    }

    private String checkOllamaStatus() {
        try {
            URL url = new URL(System.getenv().getOrDefault("OLLAMA_URL", "http://ollama:11434") + "/api/tags");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(2000);
            int code = conn.getResponseCode();
            conn.disconnect();
            return code == 200 ? "online" : "offline (" + code + ")";
        } catch (Exception e) {
            return "offline (" + e.getMessage() + ")";
        }
    }

    private String cleanTagName(String name) {
        if (name == null) return "";

        String cleaned = java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD)
                .replaceAll("[^\\p{ASCII}]", "");

        cleaned = cleaned.replaceAll("[_\\-]+", " ");

        cleaned = cleaned.replaceAll("[^a-zA-Z0-9 ]", " ")
                        .replaceAll("\\s+", " ")
                        .trim();

        String[] parts = cleaned.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isBlank()) {
                sb.append(Character.toUpperCase(p.charAt(0)))
                .append(p.substring(1).toLowerCase())
                .append(" ");
            }
        }

        return sb.toString().trim();
    }
}