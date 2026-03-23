package pt.ipleiria.estg.ei.dae.project.dtos.ai;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class TikaClient {
    private static final String TIKA_URL = System.getenv().getOrDefault("TIKA_URL", "http://tika:9998");

    public static String extractText(InputStream inputStream) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(TIKA_URL + "/tika/text").openConnection();
        conn.setDoOutput(true);
        conn.setRequestMethod("PUT");
        
        try (OutputStream out = conn.getOutputStream()) {
            inputStream.transferTo(out);
        }

        int code = conn.getResponseCode();
        if (code != 200) {
            throw new IOException("Tika server returned status: " + code);
        }

        try (InputStream response = conn.getInputStream()) {
            return new String(response.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
