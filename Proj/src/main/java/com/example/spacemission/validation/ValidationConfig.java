package com.example.spacemission.validation;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ValidationConfig {

    @Bean
    public ValidationHandler validationChain() {
        ValidationHandler head = new DistinctLocationsHandler();
        head.then(new UniquePhaseNameHandler())
                .then(new PositiveAmountHandler())
                .then(new BudgetHandler());
        return head;
    }
}
