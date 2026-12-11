package org.delcom.ifs25002springbootmonitoringp3k;

import org.junit.jupiter.api.Test;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppTest {

    private static final Path UPLOAD_DIR = Path.of("target/test-uploads-app");

    @Test
    void mainStartsServesPublicResourcesAndStopsTheApplicationContext() throws IOException, InterruptedException {
        App.main(new String[]{
                "--spring.profiles.active=test",
                "--server.port=0",
                "--vaadin.launch-browser=false",
                "--app.upload-dir=" + UPLOAD_DIR
        });

        ConfigurableApplicationContext context = App.runningContext();
        assertNotNull(context);
        assertTrue(context.isActive());

        int port = ((ServletWebServerApplicationContext) context).getWebServer().getPort();
        HttpClient client = HttpClient.newHttpClient();
        try {
            HttpResponse<String> login = get(client, port, "/login");
            assertEquals(200, login.statusCode());
            assertTrue(login.body().toLowerCase(Locale.ROOT).contains("vaadin"));

            HttpResponse<String> icon = get(client, port, "/icons/logo.svg");
            assertEquals(200, icon.statusCode());

            Files.createDirectories(UPLOAD_DIR);
            Files.writeString(UPLOAD_DIR.resolve("contoh.txt"), "halo");
            HttpResponse<String> upload = get(client, port, "/uploads/contoh.txt");
            assertEquals(200, upload.statusCode());
            assertEquals("halo", upload.body());
        } finally {
            Files.deleteIfExists(UPLOAD_DIR.resolve("contoh.txt"));
            context.close();
        }
        assertFalse(context.isActive());
    }

    private static HttpResponse<String> get(HttpClient client, int port, String path)
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
