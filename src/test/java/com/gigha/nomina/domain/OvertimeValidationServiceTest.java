package com.gigha.nomina.domain;

import com.gigha.nomina.domain.model.ValidationResult;
import com.gigha.nomina.domain.port.OvertimeValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OvertimeValidationServiceTest {

    private OvertimeValidationService service;

    @BeforeEach
    void setUp() {
        service = new OvertimeValidationService();
    }

    @Test
    @DisplayName("Registro completamente valido debe pasar")
    void validRecord_shouldPass() {
        ValidationResult result = service.validate("12345678", "HE_DIURNA", "2.5", "2024-04-01");
        assertThat(result.isValid()).isTrue();
        assertThat(result.getErrors()).isEmpty();
    }

    @Test
    @DisplayName("Todos los tipos de hora extra permitidos deben ser validos")
    void allValidTypes_shouldPass() {
        String[] types = {"HE_DIURNA", "HE_NOCTURNA", "HE_DOMINICAL", "HE_FESTIVA"};
        for (String type : types) {
            ValidationResult result = service.validate("11111111", type, "1.0", "2024-04-01");
            assertThat(result.isValid())
                    .as("Tipo %s deberia ser valido", type)
                    .isTrue();
        }
    }

    @Test
    @DisplayName("Documento vacio debe ser rechazado")
    void emptyDoc_shouldBeRejected() {
        ValidationResult result = service.validate("", "HE_DIURNA", "2.5", "2024-04-01");
        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrorSummary()).contains("DOCUMENTO_VACIO");
    }

    @Test
    @DisplayName("Documento nulo debe ser rechazado")
    void nullDoc_shouldBeRejected() {
        ValidationResult result = service.validate(null, "HE_DIURNA", "2.5", "2024-04-01");
        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrorSummary()).contains("DOCUMENTO_VACIO");
    }

    @Test
    @DisplayName("Tipo inventado debe ser rechazado")
    void invalidType_shouldBeRejected() {
        ValidationResult result = service.validate("12345678", "HE_INVENTADO", "2.5", "2024-04-01");
        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrorSummary()).contains("TIPO_INVALIDO");
    }

    @Test
    @DisplayName("Tipo vacio debe ser rechazado")
    void emptyType_shouldBeRejected() {
        ValidationResult result = service.validate("12345678", "", "2.5", "2024-04-01");
        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrorSummary()).contains("TIPO_VACIO");
    }

    @Test
    @DisplayName("Tipo en minusculas debe ser aceptado")
    void lowercaseType_shouldBeAccepted() {
        ValidationResult result = service.validate("12345678", "he_diurna", "2.5", "2024-04-01");
        assertThat(result.isValid()).isTrue();
    }

    @Test
    @DisplayName("Horas negativas deben ser rechazadas")
    void negativeHours_shouldBeRejected() {
        ValidationResult result = service.validate("12345678", "HE_DIURNA", "-1.5", "2024-04-01");
        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrorSummary()).contains("HORAS_NO_POSITIVAS");
    }

    @Test
    @DisplayName("Cero horas debe ser rechazado")
    void zeroHours_shouldBeRejected() {
        ValidationResult result = service.validate("12345678", "HE_DIURNA", "0", "2024-04-01");
        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrorSummary()).contains("HORAS_NO_POSITIVAS");
    }

    @Test
    @DisplayName("Texto no numerico en horas debe ser rechazado")
    void nonNumericHours_shouldBeRejected() {
        ValidationResult result = service.validate("12345678", "HE_DIURNA", "cero", "2024-04-01");
        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrorSummary()).contains("HORAS_NO_NUMERICAS");
    }

    @Test
    @DisplayName("Horas con coma decimal deben ser aceptadas")
    void decimalCommaHours_shouldBeAccepted() {
        ValidationResult result = service.validate("12345678", "HE_DIURNA", "2,5", "2024-04-01");
        assertThat(result.isValid()).isTrue();
    }

    @Test
    @DisplayName("Fecha vacia debe ser rechazada")
    void emptyDate_shouldBeRejected() {
        ValidationResult result = service.validate("12345678", "HE_DIURNA", "2.5", "");
        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrorSummary()).contains("FECHA_VACIA");
    }

    @Test
    @DisplayName("Registro con multiples errores debe reportarlos todos")
    void multipleErrors_shouldReportAll() {
        ValidationResult result = service.validate("", "INVALIDO", "-5", "");
        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrors()).hasSizeGreaterThanOrEqualTo(3);
    }
}