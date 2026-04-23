package com.gigha.nomina.domain.port;

import com.gigha.nomina.domain.model.DisabilityEntry;
import com.gigha.nomina.domain.model.DisabilityType;
import com.gigha.nomina.domain.model.ValidationResult;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Validador de incapacidades. Demuestra cómo añadir un nuevo tipo de novedad
 * sin tocar el código existente — sólo implementar NoveltyValidator y declarar @Bean.
 * rawFields: [0]=employeeDoc, [1]=disabilityType, [2]=days, [3]=startDate
 */
public class DisabilityValidationService implements NoveltyValidator {

    @Override
    public String noveltyType() {
        return "DISABILITY";
    }

    @Override
    public ValidationResult validate(String[] rawFields) {
        List<String> errors = new ArrayList<>();

        String employeeDoc = rawFields.length > 0 ? rawFields[0] : null;
        String type        = rawFields.length > 1 ? rawFields[1] : null;
        String daysRaw     = rawFields.length > 2 ? rawFields[2] : null;
        String dateRaw     = rawFields.length > 3 ? rawFields[3] : null;

        if (employeeDoc == null || employeeDoc.isBlank()) {
            errors.add("DOCUMENTO_VACIO: El documento del empleado es obligatorio");
        }

        if (type == null || type.isBlank()) {
            errors.add("TIPO_INCAPACIDAD_VACIO: El tipo de incapacidad es obligatorio");
        } else {
            try {
                DisabilityType.valueOf(type.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                errors.add("TIPO_INCAPACIDAD_INVALIDO: '" + type + "' no es válido (GENERAL, PROFESIONAL, MATERNIDAD, PATERNIDAD)");
            }
        }

        if (daysRaw == null || daysRaw.isBlank()) {
            errors.add("DIAS_VACIOS: La cantidad de días es obligatoria");
        } else {
            try {
                int days = Integer.parseInt(daysRaw.trim());
                if (days <= 0) errors.add("DIAS_NO_POSITIVOS: Los días deben ser mayores a 0");
            } catch (NumberFormatException e) {
                errors.add("DIAS_NO_NUMERICOS: '" + daysRaw + "' no es un número entero válido");
            }
        }

        if (dateRaw == null || dateRaw.isBlank()) {
            errors.add("FECHA_VACIA: La fecha de inicio es obligatoria");
        } else {
            try {
                LocalDate.parse(dateRaw.trim());
            } catch (DateTimeParseException e) {
                errors.add("FECHA_INVALIDA: '" + dateRaw + "' no tiene formato yyyy-MM-dd");
            }
        }

        return errors.isEmpty() ? ValidationResult.ok() : ValidationResult.fail(errors);
    }

    @Override
    public NoveltyEntry parse(String[] rawFields, String tenantId) {
        return new DisabilityEntry(
                rawFields[0].trim(),
                DisabilityType.valueOf(rawFields[1].trim().toUpperCase()),
                Integer.parseInt(rawFields[2].trim()),
                LocalDate.parse(rawFields[3].trim()),
                tenantId
        );
    }
}
