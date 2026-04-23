package com.gigha.nomina.infrastructure.config;

import com.gigha.nomina.domain.port.NoveltyValidator;
import com.gigha.nomina.domain.port.OvertimeValidationService;
import com.gigha.nomina.domain.port.DisabilityValidationService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Configuration
public class DomainConfig {

    @Bean
    public OvertimeValidationService overtimeValidationService() {
        return new OvertimeValidationService();
    }

    @Bean
    public DisabilityValidationService disabilityValidationService() {
        return new DisabilityValidationService();
    }

    /**
     * Registro central de validadores por tipo de novedad.
     * Para añadir un nuevo tipo basta con declarar un @Bean que implemente NoveltyValidator.
     */
    @Bean
    public Map<String, NoveltyValidator> noveltyValidatorRegistry(List<NoveltyValidator> validators) {
        return validators.stream()
                .collect(Collectors.toMap(
                        v -> v.noveltyType().toUpperCase(),
                        Function.identity()
                ));
    }
}
