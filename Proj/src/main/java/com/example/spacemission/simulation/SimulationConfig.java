package com.example.spacemission.simulation;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

@Configuration
public class SimulationConfig {

    @Bean(destroyMethod = "shutdownNow")
    public ScheduledExecutorService simulationScheduler() {
        return Executors.newScheduledThreadPool(2);
    }
}
