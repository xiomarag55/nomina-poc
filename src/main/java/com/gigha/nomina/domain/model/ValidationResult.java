package com.gigha.nomina.domain.model;

import lombok.Getter;

import java.util.List;

@Getter
public class ValidationResult {

    private final List<String> errors;

    private ValidationResult(List<String> errors) {
        this.errors = errors;
    }

    public static ValidationResult ok() {
        return new ValidationResult(List.of());
    }

    public static ValidationResult fail(List<String> errors) {
        return new ValidationResult(List.copyOf(errors));
    }

    public boolean isValid() {
        return errors.isEmpty();
    }

    public String getErrorSummary() {
        return String.join(" | ", errors);
    }
}
