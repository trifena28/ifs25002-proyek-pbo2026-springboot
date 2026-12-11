package org.delcom.ifs25002springbootmonitoringp3k.config;

import jakarta.servlet.ServletContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.ApplicationContext;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class WebConfigTest {

    @Test
    void uploadsAreServedFromConfiguredDirectory(@TempDir Path tempDir) {
        WebConfig webConfig = new WebConfig(tempDir.toString());
        ResourceHandlerRegistry registry = new ResourceHandlerRegistry(
                mock(ApplicationContext.class), mock(ServletContext.class));

        webConfig.addResourceHandlers(registry);

        assertTrue(registry.hasMappingForPattern("/uploads/**"));
    }
}
