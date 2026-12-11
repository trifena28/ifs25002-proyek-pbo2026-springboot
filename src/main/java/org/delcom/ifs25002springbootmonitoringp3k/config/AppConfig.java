package org.delcom.ifs25002springbootmonitoringp3k.config;

import org.delcom.ifs25002springbootmonitoringp3k.adapter.ai.FallbackMedicineAiService;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.ai.FallbackSymptomAiService;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.ai.LocalMedicineAiService;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.ai.LocalSymptomAiService;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.ai.OpenAiMedicineAiService;
import org.delcom.ifs25002springbootmonitoringp3k.adapter.ai.OpenAiSymptomAiService;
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
import org.delcom.ifs25002springbootmonitoringp3k.framework.auth.BcryptPasswordHasher;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.AiProcurementUseCase;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.AuthUseCase;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.MedicineUseCase;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.StockMovementUseCase;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.SymptomCheckerUseCase;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.UserUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.time.Clock;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Composition root: seluruh dependency dirakit di satu tempat.
 */
@Configuration
public class AppConfig {

    @Bean
    public PasswordHasher passwordHasher() {
        return new BcryptPasswordHasher();
    }

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public UserRepository userRepository(DataSource dataSource) {
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    public MedicineRepository medicineRepository(DataSource dataSource) {
        return new JdbcMedicineRepository(dataSource);
    }

    @Bean
    public StockMovementRepository stockMovementRepository(DataSource dataSource) {
        return new JdbcStockMovementRepository(dataSource);
    }

    @Bean
    public AuthUseCase authUseCase(UserRepository userRepository, PasswordHasher passwordHasher) {
        return new AuthUseCase(userRepository, passwordHasher);
    }

    @Bean
    public AuthPresenter authPresenter(AuthUseCase authUseCase) {
        return new AuthPresenter(authUseCase);
    }

    @Bean
    public DashboardPresenter dashboardPresenter(MedicineUseCase medicineUseCase) {
        return new DashboardPresenter(medicineUseCase);
    }

    @Bean
    public MedicineUseCase medicineUseCase(MedicineRepository medicineRepository, Clock clock) {
        return new MedicineUseCase(medicineRepository, clock);
    }

    @Bean
    public StockMovementUseCase stockMovementUseCase(MedicineRepository medicineRepository,
                                                     StockMovementRepository stockMovementRepository,
                                                     Clock clock) {
        return new StockMovementUseCase(medicineRepository, stockMovementRepository, clock);
    }

    @Bean
    public UserUseCase userUseCase(UserRepository userRepository,
                                   StockMovementRepository stockMovementRepository,
                                   PasswordHasher passwordHasher) {
        return new UserUseCase(userRepository, stockMovementRepository, passwordHasher);
    }

    @Bean
    public MedicineAiService medicineAiService(MedicineRepository medicineRepository,
                                               Clock clock,
                                               @Value("${OPENAI_ENDPOINT:https://delcom.org/api/v1}") String endpoint,
                                               @Value("${OPENAI_KEY:}") String apiKey,
                                               @Value("${OPENAI_MODEL:gpt-4o-mini}") String model) {
        if (apiKey == null || apiKey.isBlank()) {
            return new LocalMedicineAiService(medicineRepository, clock);
        }
        return new FallbackMedicineAiService(
                new OpenAiMedicineAiService(endpoint, apiKey, model),
                new LocalMedicineAiService(medicineRepository, clock));
    }

    @Bean
    public AiProcurementUseCase aiProcurementUseCase(MedicineAiService medicineAiService,
                                                     MedicineRepository medicineRepository,
                                                     StockMovementUseCase stockMovementUseCase,
                                                     Clock clock) {
        return new AiProcurementUseCase(medicineAiService, medicineRepository, stockMovementUseCase, clock);
    }

    @Bean
    public SymptomAiService symptomAiService(MedicineRepository medicineRepository,
                                             @Value("${OPENAI_ENDPOINT:https://delcom.org/api/v1}") String endpoint,
                                             @Value("${OPENAI_KEY:}") String apiKey,
                                             @Value("${OPENAI_MODEL:gpt-4o-mini}") String model) {
        if (apiKey == null || apiKey.isBlank()) {
            return new LocalSymptomAiService(medicineRepository);
        }
        return new FallbackSymptomAiService(
                new OpenAiSymptomAiService(endpoint, apiKey, model),
                new LocalSymptomAiService(medicineRepository));
    }

    @Bean
    public SymptomCheckerUseCase symptomCheckerUseCase(SymptomAiService symptomAiService,
                                                       MedicineRepository medicineRepository) {
        return new SymptomCheckerUseCase(symptomAiService, medicineRepository);
    }

    @Bean
    public FileStorage fileStorage(@Value("${app.upload-dir:uploads}") String uploadDir) {
        return new LocalFileStorage(uploadDir);
    }

    @Bean
    public SchemaInitializer schemaInitializer(DataSource dataSource,
                                               UserRepository userRepository,
                                               MedicineRepository medicineRepository,
                                               PasswordHasher passwordHasher,
                                               @Value("${app.root-username:admin}") String rootUsername,
                                               @Value("${app.root-password:admin}") String rootPassword) {
        return new SchemaInitializer(dataSource, userRepository, medicineRepository, passwordHasher,
                rootUsername, rootPassword);
    }

    @Bean(destroyMethod = "shutdown")
    public ExecutorService aiExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
