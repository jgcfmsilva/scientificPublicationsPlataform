package pt.ipleiria.estg.ei.dae.project.dtos.ai;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import java.io.StringReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

@ApplicationScoped
public class OllamaClient {

    private static final String OLLAMA_URL = System.getenv().getOrDefault("OLLAMA_URL", "http://ollama:11434");
    private static final String MODEL = System.getenv().getOrDefault("LLM_MODEL", "mistral:7b");

    private final HttpClient http = HttpClient.newHttpClient();

    public String summarize(String text) throws Exception {
        String prompt = """
        Resume o seguinte texto em português de Portugal, de forma académica e neutra,
        com 5 a 7 pontos principais e, se aplicável, um parágrafo final com conclusões.
        Se o texto for muito curto, apenas faz um resumo simples, não inventes informação.
        Texto:
        """ + text;

        return sendPrompt(prompt);
    }

    public String summarizeWithPrompt(String text, String prompt) throws Exception {
        String aiInstructions = """
        Prompt:
        """ + prompt + """
        Texto:
        """ + text;

        return sendPrompt(aiInstructions);
    }
    
    public String customPrompt(String prompt) throws Exception {
        return sendPrompt(prompt);
    }

    private String sendPrompt(String prompt) throws Exception {
        JsonObject body = Json.createObjectBuilder()
                .add("model", MODEL)
                .add("prompt", prompt)
                .add("stream", false)
                .build();

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(OLLAMA_URL + "/api/generate"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();

        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());

        JsonObject json = Json.createReader(new StringReader(res.body())).readObject();
        return json.getString("response", "(no response)");
    }
}