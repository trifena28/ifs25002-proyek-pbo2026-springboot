package org.delcom.ifs25002springbootmonitoringp3k.adapter.ai;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.SymptomRecommendation;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.SymptomAiService;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Adapter HTTP OpenAI-compatible untuk konsultasi gejala.
 */
public class OpenAiSymptomAiService implements SymptomAiService {

    static final String SYSTEM_PROMPT = "Anda asisten apoteker P3K asrama. Pengguna akan menceritakan gejalanya. "
            + "Kembalikan HANYA JSON array: [{\"name\":string,\"category\":string,\"unit\":string,"
            + "\"dosage\":string,\"reason\":string,\"warning\":string,\"availableStock\":int>=0}]. "
            + "Beri maksimal 5 obat yang relevan, dosis umum, alasan, dan peringatan. "
            + "Jangan menyarankan antibiotik tanpa resep. Ingatkan bahwa ini bukan diagnosis medis.";

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final HttpClient httpClient;

    public OpenAiSymptomAiService(String endpoint, String apiKey, String model) {
        this(endpoint, apiKey, model, HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build());
    }

    public OpenAiSymptomAiService(String endpoint, String apiKey, String model, HttpClient httpClient) {
        if (endpoint == null || endpoint.isBlank()) {
            throw new IllegalArgumentException("OPENAI_ENDPOINT wajib diisi");
        }
        this.endpoint = endpoint;
        this.apiKey = apiKey;
        this.model = model;
        this.httpClient = httpClient;
    }

    @Override
    public List<SymptomRecommendation> analyze(String symptoms) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(chatUrl()))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody(symptoms)))
                .build();

        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new DomainException("Gagal menghubungi layanan AI");
        } catch (IOException exception) {
            throw new DomainException("Gagal menghubungi layanan AI");
        }

        if (response.statusCode() != 200) {
            throw new DomainException("Layanan AI gagal (HTTP " + response.statusCode() + ")");
        }
        String content = extractContent(response.body());
        if (content.isBlank()) {
            throw new DomainException("Respons AI kosong");
        }
        return parseRecommendations(content);
    }

    private String chatUrl() {
        return endpoint.replaceAll("/+$", "") + "/chat/completions";
    }

    private String requestBody(String symptoms) {
        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0,
                "messages", List.of(
                        Map.of("role", "system", "content", SYSTEM_PROMPT),
                        Map.of("role", "user", "content", symptoms)));
        return MAPPER.writeValueAsString(body);
    }

    private static String extractContent(String body) {
        try {
            JsonNode root = MAPPER.readTree(body);
            return root.path("choices").path(0).path("message").path("content").asString("");
        } catch (JacksonException exception) {
            throw new DomainException("Respons AI tidak valid");
        }
    }

    static List<SymptomRecommendation> parseRecommendations(String content) {
        String cleaned = content.replace("```json", "").replace("```", "").trim();
        try {
            JsonNode root = MAPPER.readTree(cleaned);
            if (!root.isArray()) {
                throw new DomainException("Respons AI harus berupa array JSON");
            }
            List<SymptomRecommendation> recommendations = new ArrayList<>();
            for (JsonNode node : root) {
                SymptomRecommendation recommendation = new SymptomRecommendation(
                        node.path("name").asString(""),
                        node.path("category").asString(""),
                        node.path("unit").asString(""),
                        node.path("dosage").asString(""),
                        node.path("reason").asString(""),
                        node.path("warning").asString(""),
                        node.path("availableStock").asInt(0));
                if (recommendation.isValid()) {
                    recommendations.add(recommendation);
                }
            }
            return recommendations;
        } catch (JacksonException exception) {
            throw new DomainException("Respons AI tidak valid");
        }
    }
}
