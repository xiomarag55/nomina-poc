package com.gigha.nomina.domain.port;

import com.gigha.nomina.domain.model.ValidationResult;

/**
 * Puerto (Strategy) de validación para un tipo de novedad.
 * Cada tipo de novedad tiene su propia implementación registrada en NoveltyValidatorRegistry.
 */
public interface NoveltyValidator {
    String noveltyType();
    ValidationResult validate(String[] rawFields);
    NoveltyEntry parse(String[] rawFields, String tenantId);
}
