package org.delcom.ifs25002springbootmonitoringp3k.config;

import org.delcom.ifs25002springbootmonitoringp3k.adapter.ai.FallbackMedicineAiService;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.ai.FallbackSymptomAiService;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.ai.LocalMedicineAiService;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.ai.LocalSymptomAiService;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.presenter.AuthPresenter;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.presenter.DashboardPresenter;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.repository.JdbcMedicineRepository;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.repository.JdbcStockMovementRepository;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.repository.SchemaInitializer;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.storage.LocalFileStorage;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.FileStorage;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.MedicineAiService;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.PasswordHasher;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.SymptomAiService;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.MedicineRepository;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.StockMovementRepository;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.UserRepository;
import org.delcom.ifs25002springbootmonitoringp3k.support.TestDatabase;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.AiProcurementUseCase;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.AuthUseCase;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.MedicineUseCase;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.StockMovementUseCase;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.SymptomCheckerUseCase;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.UserUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.sql.DataSource;
import java.nio.file.Path;
import java.time.Clock;
import java.util.concurrent.ExecutorService;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppConfigTest {

    @Test
    void beanFactoryMethodsCreateConcreteImplementations(@TempDir Path tempDir) {
        AppConfig config = new AppConfig();
        DataSource dataSource = TestDatabase.newDataSource();

        PasswordHasher passwordHasher = config.passwordHasher();
        assertNotNull(passwordHasher.hash("rahasia123"));

        Clock clock = config.clock();
        assertNotNull(clock.getZone());

        UserRepository userRepository = config.userRepository(dataSource);
        assertTrue(userRepository instanceof JdbcUserRepository);

        MedicineRepository medicineRepository = config.medicineRepository(dataSource);
        assertTrue(medicineRepository instanceof JdbcMedicineRepository);

        StockMovementRepository movementRepository = config.stockMovementRepository(dataSource);
        assertTrue(movementRepository instanceof JdbcStockMovementRepository);

        AuthUseCase authUseCase = config.authUseCase(userRepository, passwordHasher);
        AuthPresenter authPresenter = config.authPresenter(authUseCase);
        assertNotNull(authPresenter);

        MedicineUseCase medicineUseCase = config.medicineUseCase(medicineRepository, clock);
        DashboardPresenter dashboardPresenter = config.dashboardPresenter(medicineUseCase);
        assertNotNull(dashboardPresenter);

        StockMovementUseCase movementUseCase = config.stockMovementUseCase(medicineRepository,
                movementRepository, clock);
        UserUseCase userUseCase = config.userUseCase(userRepository, movementRepository, passwordHasher);
        assertNotNull(userUseCase);
        assertNotNull(movementUseCase);

        MedicineAiService localAiService = config.medicineAiService(medicineRepository, clock,
                "http://localhost:1", "", "model");
        assertTrue(localAiService instanceof LocalMedicineAiService);
        MedicineAiService nullKeyAiService = config.medicineAiService(medicineRepository, clock,
                "http://localhost:1", null, "model");
        assertTrue(nullKeyAiService instanceof LocalMedicineAiService);

        MedicineAiService aiService = config.medicineAiService(medicineRepository, clock,
                "http://localhost:1", "key", "model");
        assertTrue(aiService instanceof FallbackMedicineAiService);
        AiProcurementUseCase aiUseCase = config.aiProcurementUseCase(aiService, medicineRepository,
                movementUseCase, clock);
        assertNotNull(aiUseCase);

        SymptomAiService localSymptomAiService = config.symptomAiService(medicineRepository,
                "http://localhost:1", "", "model");
        assertTrue(localSymptomAiService instanceof LocalSymptomAiService);
        SymptomAiService nullKeySymptomAiService = config.symptomAiService(medicineRepository,
                "http://localhost:1", null, "model");
        assertTrue(nullKeySymptomAiService instanceof LocalSymptomAiService);

        SymptomAiService symptomAiService = config.symptomAiService(medicineRepository,
                "http://localhost:1", "key", "model");
        assertTrue(symptomAiService instanceof FallbackSymptomAiService);
        SymptomCheckerUseCase symptomCheckerUseCase = config.symptomCheckerUseCase(symptomAiService,
                medicineRepository);
        assertNotNull(symptomCheckerUseCase);

        FileStorage fileStorage = config.fileStorage(tempDir.toString());
        assertTrue(fileStorage instanceof LocalFileStorage);

        SchemaInitializer initializer = config.schemaInitializer(dataSource, userRepository,
                medicineRepository, passwordHasher, "admin", "admin");
        assertNotNull(initializer);

        ExecutorService executor = config.aiExecutor();
        try {
            assertNotNull(executor);
        } finally {
            executor.shutdownNow();
        }
    }
}
