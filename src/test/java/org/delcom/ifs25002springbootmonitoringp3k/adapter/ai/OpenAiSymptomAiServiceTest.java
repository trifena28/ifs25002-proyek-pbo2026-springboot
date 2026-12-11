package org.delcom.ifs25002springbootmonitoringp3k.adapter.ai;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.SymptomRecommendation;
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

class OpenAiSymptomAiServiceTest {

    private HttpServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void constructorRequiresEndpoint() {
        assertThrows(IllegalArgumentException.class,
                () -> new OpenAiSymptomAiService(null, "key", "model"));
        assertThrows(IllegalArgumentException.class,
                () -> new OpenAiSymptomAiService("  ", "key", "model"));
    }

    @Test
    void analyzeParsesValidJsonAndSendsOpenAiRequest() throws IOException {
        AtomicReference<String> requestBody = new AtomicReference<>();
        AtomicReference<String> authorization = new AtomicReference<>();
        startServer(exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            String content = """
                    ```json
                    [{"name":"Paracetamol 500mg","category":"Analgesik","unit":"strip",
                      "dosage":"1 tablet, 3x sehari","reason":"membantu demam",
                      "warning":"jangan melebihi 4 gram","availableStock":2},
                     {"name":"","category":"X","unit":"pcs","dosage":"1","reason":"invalid",
                      "warning":"","availableStock":1}]
                    ```
                    """;
            respond(exchange, 200, openAiBody(content));
        });

        OpenAiSymptomAiService service = new OpenAiSymptomAiService(
                endpoint() + "/", "secret-key", "model-x");
        List<SymptomRecommendation> result = service.analyze("demam dan sakit kepala");

        assertEquals(1, result.size());
        assertEquals("Paracetamol 500mg", result.getFirst().medicineName());
        assertEquals("1 tablet, 3x sehari", result.getFirst().dosage());
        assertEquals(2, result.getFirst().availableStock());
        assertTrue(requestBody.get().contains("\"model\":\"model-x\""));
        assertTrue(requestBody.get().contains("demam dan sakit kepala"));
        assertTrue(requestBody.get().contains("asisten apoteker"));
        assertEquals("Bearer secret-key", authorization.get());
    }

    @Test
    void analyzeRejectsHttpErrors() throws IOException {
        startServer(exchange -> respond(exchange, 500, "boom"));
        OpenAiSymptomAiService service = new OpenAiSymptomAiService(endpoint(), "key", "model");

        DomainException exception = assertThrows(DomainException.class, () -> service.analyze("demam"));
        assertEquals("Layanan AI gagal (HTTP 500)", exception.getMessage());
    }

    @Test
    void analyzeRejectsInvalidResponseBodies() throws IOException {
        startServer(exchange -> respond(exchange, 200, "bukan json"));
        OpenAiSymptomAiService service = new OpenAiSymptomAiService(endpoint(), "key", "model");
        assertEquals("Respons AI tidak valid",
                assertThrows(DomainException.class, () -> service.analyze("demam")).getMessage());
    }

    @Test
    void analyzeRejectsEmptyContent() throws IOException {
        startServer(exchange -> respond(exchange, 200,
                "{\"choices\":[{\"message\":{\"content\":\"\"}}]}"));
        OpenAiSymptomAiService service = new OpenAiSymptomAiService(endpoint(), "key", "model");
        assertEquals("Respons AI kosong",
                assertThrows(DomainException.class, () -> service.analyze("demam")).getMessage());
    }

    @Test
    void analyzeWrapsIoFailures() {
        OpenAiSymptomAiService service = new OpenAiSymptomAiService(
                "http://localhost:1", "key", "model");
        assertEquals("Gagal menghubungi layanan AI",
                assertThrows(DomainException.class, () -> service.analyze("demam")).getMessage());
    }

    @Test
    void analyzeWrapsInterruptedCalls() {
        OpenAiSymptomAiService service = new OpenAiSymptomAiService("http://localhost", "key", "model",
                new InterruptingHttpClient());

        DomainException exception = assertThrows(DomainException.class, () -> service.analyze("demam"));
        assertEquals("Gagal menghubungi layanan AI", exception.getMessage());
        assertTrue(Thread.currentThread().isInterrupted());
        Thread.interrupted();
    }

    @Test
    void parseRecommendationsHandlesFencesInvalidItemsAndMalformedJson() {
        List<SymptomRecommendation> parsed = OpenAiSymptomAiService.parseRecommendations("""
                ```json
                [{"name":"A","category":"B","unit":"C","dosage":"D","reason":"E",
                  "warning":"F","availableStock":2},
                 {"name":"A","category":"B","unit":"C","dosage":"D","reason":"E",
                  "warning":"F","availableStock":-1}]
                ```
                """);
        assertEquals(1, parsed.size());
        assertEquals("A", parsed.getFirst().medicineName());
        assertEquals("F", parsed.getFirst().warning());

        assertThrows(DomainException.class,
                () -> OpenAiSymptomAiService.parseRecommendations("{\"bukan\":\"array\"}"));
        assertThrows(DomainException.class,
                () -> OpenAiSymptomAiService.parseRecommendations("["));
        assertEquals(List.of(), OpenAiSymptomAiService.parseRecommendations("[]"));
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
