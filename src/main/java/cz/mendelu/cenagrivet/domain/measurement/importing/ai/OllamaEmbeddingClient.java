package cz.mendelu.cenagrivet.domain.measurement.importing.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class OllamaEmbeddingClient {
    private final String baseUrl;
    private final String model;
    private final HttpClient http;
    private final ObjectMapper mapper = new ObjectMapper();

    public OllamaEmbeddingClient(String baseUrl, String model) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length()-1) : baseUrl;
        this.model = model;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    public double[] embed(String text) {
        try {
            String payload = "{\"model\":\"" + model + "\",\"prompt\":" + mapper.writeValueAsString(text) + "}";
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/embeddings"))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() / 100 != 2) {
                throw new RuntimeException("Ollama embeddings HTTP " + resp.statusCode() + ": " + resp.body());
            }
            EmbeddingResponse body = mapper.readValue(resp.body(), EmbeddingResponse.class);
            if (body == null || body.embedding == null || body.embedding.length == 0) {
                throw new RuntimeException("Empty embedding from Ollama");
            }
            return body.embedding;
        } catch (Exception e) {
            throw new RuntimeException("Embedding failed: " + e.getMessage(), e);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class EmbeddingResponse {
        public double[] embedding;
    }

    public static double cosine(double[] a, double[] b) {
        if (a.length != b.length) throw new IllegalArgumentException("Vector dims mismatch");
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < a.length; i++) {
            double x = a[i], y = b[i];
            dot += x * y; na += x * x; nb += y * y;
        }
        double denom = Math.sqrt(na) * Math.sqrt(nb);
        return denom == 0 ? 0.0 : (dot / denom);
    }
}