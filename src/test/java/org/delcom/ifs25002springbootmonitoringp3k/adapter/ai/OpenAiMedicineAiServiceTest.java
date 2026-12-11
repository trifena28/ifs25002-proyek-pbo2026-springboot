package org.delcom.ifs25002springbootmonitoringp3k.adapter.ai;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.ProcurementSuggestion;
import org.delcom.ifs25002springbootmonitoringp3k.domain.exception.DomainException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.CookieHandler;
import java.net.InetSocketAddress;
import java.net.ProxySelector;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenAiMedicineAiServiceTest {

    private HttpServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void constructorRequiresEndpoint() {
        assertThrows(IllegalArgumentException.class, () -> new OpenAiMedicineAiService(null, "key", "model"));
        assertThrows(IllegalArgumentException.class, () -> new OpenAiMedicineAiService("  ", "key", "model"));
    }

    @Test
    void generateParsesValidJsonAndSendsOpenAiRequest() throws IOException {
        AtomicReference<String> requestBody = new AtomicReference<>();
        AtomicReference<String> authorization = new AtomicReference<>();
        startServer(exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            String content = """
                    ```json
                    [{"name":"Paracetamol 500mg","category":"Analgesik","unit":"strip","suggestedQuantity":10,"reason":"tipis"},
                     {"name":"","category":"X","unit":"pcs","suggestedQuantity":5,"reason":"invalid"}]
                    ```
                    """;
            respond(exchange, 200, openAiBody(content));
        });

        OpenAiMedicineAiService service = new OpenAiMedicineAiService(endpoint() + "/", "secret-key", "model-x");
        List<ProcurementSuggestion> result = service.generate("Rekomendasi pengadaan");

        assertEquals(1, result.size());
        assertEquals("Paracetamol 500mg", result.getFirst().name());
        assertEquals(10, result.getFirst().suggestedQuantity());
        assertTrue(requestBody.get().contains("\"model\":\"model-x\""));
        assertTrue(requestBody.get().contains("Rekomendasi pengadaan"));
        assertTrue(requestBody.get().contains("asisten stok obat"));
        assertEquals("Bearer secret-key", authorization.get());
    }

    @Test
    void generateRejectsHttpErrors() throws IOException {
        startServer(exchange -> respond(exchange, 500, "boom"));
        OpenAiMedicineAiService service = new OpenAiMedicineAiService(endpoint(), "key", "model");

        DomainException exception = assertThrows(DomainException.class, () -> service.generate("x"));
        assertEquals("Layanan AI gagal (HTTP 500)", exception.getMessage());
    }

    @Test
    void generateRejectsInvalidResponseBodies() throws IOException {
        startServer(exchange -> respond(exchange, 200, "bukan json"));
        OpenAiMedicineAiService service = new OpenAiMedicineAiService(endpoint(), "key", "model");
        assertEquals("Respons AI tidak valid",
                assertThrows(DomainException.class, () -> service.generate("x")).getMessage());
    }

    @Test
    void generateRejectsEmptyContent() throws IOException {
        startServer(exchange -> respond(exchange, 200,
                "{\"choices\":[{\"message\":{\"content\":\"\"}}]}"));
        OpenAiMedicineAiService service = new OpenAiMedicineAiService(endpoint(), "key", "model");
        assertEquals("Respons AI kosong",
                assertThrows(DomainException.class, () -> service.generate("x")).getMessage());
    }

    @Test
    void generateWrapsIoFailures() {
        OpenAiMedicineAiService service = new OpenAiMedicineAiService("http://localhost:1", "key", "model");
        assertEquals("Gagal menghubungi layanan AI",
                assertThrows(DomainException.class, () -> service.generate("x")).getMessage());
    }

    @Test
    void generateWrapsInterruptedCalls() {
        OpenAiMedicineAiService service = new OpenAiMedicineAiService("http://localhost", "key", "model",
                new InterruptingHttpClient());

        DomainException exception = assertThrows(DomainException.class, () -> service.generate("x"));
        assertEquals("Gagal menghubungi layanan AI", exception.getMessage());
        assertTrue(Thread.currentThread().isInterrupted());
        Thread.interrupted();
    }

    @Test
    void parseSuggestionsHandlesFencesInvalidItemsAndMalformedJson() {
        List<ProcurementSuggestion> parsed = OpenAiMedicineAiService.parseSuggestions("""
                ```json
                [{"name":"A","category":"B","unit":"C","suggestedQuantity":2,"reason":"ok"},
                 {"name":"","category":"B","unit":"C","suggestedQuantity":2,"reason":"bad"}]
                ```
                """);
        assertEquals(1, parsed.size());
        assertEquals("A", parsed.getFirst().name());

        assertThrows(DomainException.class,
                () -> OpenAiMedicineAiService.parseSuggestions("{\"bukan\":\"array\"}"));
        assertThrows(DomainException.class,
                () -> OpenAiMedicineAiService.parseSuggestions("["));
        assertEquals(List.of(), OpenAiMedicineAiService.parseSuggestions("[]"));
    }

    private void startServer(ExchangeHandler handler) throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/chat/completions", exchange -> handler.handle(exchange));
        server.start();
    }

    private String endpoint() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String body)
            throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static String openAiBody(String content) {
        String escaped = content.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "");
        return "{\"choices\":[{\"message\":{\"content\":\"" + escaped + "\"}}]}";
    }

    @FunctionalInterface
    private interface ExchangeHandler {
        void handle(com.sun.net.httpserver.HttpExchange exchange) throws IOException;
    }

    private static final class InterruptingHttpClient extends HttpClient {

        @Override
        public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> bodyHandler)
                throws IOException, InterruptedException {
            throw new InterruptedException("interrupted");
        }

        @Override
        public Optional<CookieHandler> cookieHandler() {
            return Optional.empty();
        }

        @Override
        public Optional<Duration> connectTimeout() {
            return Optional.empty();
        }

        @Override
        public Redirect followRedirects() {
            return Redirect.NEVER;
        }

        @Override
        public Optional<ProxySelector> proxy() {
            return Optional.empty();
        }

        @Override
        public SSLContext sslContext() {
            return null;
        }

        @Override
        public SSLParameters sslParameters() {
            return new SSLParameters();
        }

        @Override
        public Optional<java.net.Authenticator> authenticator() {
            return Optional.empty();
        }

        @Override
        public Version version() {
            return Version.HTTP_1_1;
        }

        @Override
        public Optional<Executor> executor() {
            return Optional.empty();
        }

        @Override
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request,
                                                               HttpResponse.BodyHandler<T> bodyHandler) {
            return CompletableFuture.failedFuture(new UnsupportedOperationException());
        }

        @Override
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request,
                                                               HttpResponse.BodyHandler<T> bodyHandler,
                                                               HttpResponse.PushPromiseHandler<T> pushPromiseHandler) {
            return CompletableFuture.failedFuture(new UnsupportedOperationException());
        }
    }
}
