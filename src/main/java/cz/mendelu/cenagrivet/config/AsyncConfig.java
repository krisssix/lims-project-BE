package cz.mendelu.cenagrivet.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Konfigurace pro asynchronní zpracování.
 * 
 * <p>
 * Tato konfigurace umožňuje asynchronní zpracování požadavků,
 * což je užitečné pro integrační endpointy s vysokou zátěží.
 * </p>
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    /**
     * Thread pool pro asynchronní zpracování device integration.
     * 
     * <p>
     * Konfigurace:
     * <ul>
     * <li>Core pool: 5 vláken (vždy běží)</li>
     * <li>Max pool: 20 vláken (při zátěži)</li>
     * <li>Queue capacity: 100 (fronta čekajících úloh)</li>
     * </ul>
     * </p>
     */
    @Bean(name = "deviceIntegrationExecutor")
    public Executor deviceIntegrationExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(20);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("DeviceIngest-");
        executor.initialize();
        return executor;
    }
}
