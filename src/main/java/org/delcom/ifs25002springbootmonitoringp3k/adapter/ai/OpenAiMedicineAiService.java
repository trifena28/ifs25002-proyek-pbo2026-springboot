package org.delcom.ifs25002springbootmonitoringp3k.adapter.ai;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.ProcurementSuggestion;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.MedicineAiService;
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
 * Adapter HTTP OpenAI-compatible. Tidak memakai API nyata saat pengujian.
 */
public class OpenAiMedicineAiService implements MedicineAiService {

    static final String SYSTEM_PROMPT = "Anda asisten stok obat P3K asrama. Kembalikan HANYA JSON array: "
            + "[{\"name\":string,\"category\":string,\"unit\":string,"
            + "\"suggestedQuantity\":int>0,\"reason\":string}]";

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final HttpClient httpClient;

    public OpenAiMedicineAiService(String endpoint, String apiKey, String model) {
        this(endpoint, apiKey, model, HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build());
    }

    public OpenAiMedicineAiService(String endpoint, String apiKey, String model, HttpClient httpClient) {
        if (endpoint == null || endpoint.isBlank()) {
            throw new IllegalArgumentException("OPENAI_ENDPOINT wajib diisi");
        }
        this.endpoint = endpoint;
        this.apiKey = apiKey;
        this.model = model;
        this.httpClient = httpClient;
    }

    @Override
    public List<ProcurementSuggestion> generate(String prompt) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(chatUrl()))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody(prompt)))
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
        return parseSuggestions(content);
    }

    private String chatUrl() {
        return endpoint.replaceAll("/+$", "") + "/chat/completions";
    }

    private String requestBody(String prompt) {
        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0,
                "messages", List.of(
                        Map.of("role", "system", "content", SYSTEM_PROMPT),
                        Map.of("role", "user", "content", prompt)));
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

    static List<ProcurementSuggestion> parseSuggestions(String content) {
        String cleaned = content.replace("```json", "").replace("```", "").trim();
        try {
            JsonNode root = MAPPER.readTree(cleaned);
            if (!root.isArray()) {
                throw new DomainException("Respons AI harus berupa array JSON");
            }
            List<ProcurementSuggestion> suggestions = new ArrayList<>();
            for (JsonNode node : root) {
                ProcurementSuggestion suggestion = new ProcurementSuggestion(
                        node.path("name").asString(""),
                        node.path("category").asString(""),
                        node.path("unit").asString(""),
                        node.path("suggestedQuantity").asInt(0),
                        node.path("reason").asString(""));
                if (suggestion.isValid()) {
                    suggestions.add(suggestion);
                }
            }
            return suggestions;
        } catch (JacksonException exception) {
            throw new DomainException("Respons AI tidak valid");
        }
    }
}
