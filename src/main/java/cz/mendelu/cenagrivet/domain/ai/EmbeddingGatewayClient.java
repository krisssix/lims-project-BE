package cz.mendelu.cenagrivet.domain.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

public class EmbeddingGatewayClient {
    private final String baseUrl;
    private final HttpClient http;
    private final ObjectMapper mapper = new ObjectMapper();

    public EmbeddingGatewayClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length()-1) : baseUrl;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    public List<double[]> embedBatch(List<String> texts) {
        try {
            var payload = mapper.writeValueAsString(new EmbedBatchRequest(texts));
            var req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/embed_batch"))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                    .build();
            var resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() / 100 != 2) {
                throw new RuntimeException("AI gateway HTTP " + resp.statusCode() + ": " + resp.body());
            }
            var body = mapper.readValue(resp.body(), EmbedBatchResponse.class);
            return body.embeddings;
        } catch (Exception e) {
            throw new RuntimeException("AI gateway embed_batch failed: " + e.getMessage(), e);
        }
    }

    public static double cosine(double[] a, double[] b) {
        if (a.length != b.length) throw new IllegalArgumentException("Vector dims mismatch");
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < a.length; i++) { dot += a[i]*b[i]; na += a[i]*a[i]; nb += b[i]*b[i]; }
        double denom = Math.sqrt(na) * Math.sqrt(nb);
        return denom == 0 ? 0.0 : (dot / denom);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class EmbedBatchRequest {
        public List<String> texts;
        public EmbedBatchRequest() {}
        public EmbedBatchRequest(List<String> t) { this.texts = t; }
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class EmbedBatchResponse {
        public List<double[]> embeddings;
        public String model;
    }
}