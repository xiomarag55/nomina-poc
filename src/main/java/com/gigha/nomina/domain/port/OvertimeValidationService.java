package com.gigha.nomina.domain.port;

import com.gigha.nomina.domain.model.OvertimeEntry;
import com.gigha.nomina.domain.model.OvertimeType;
import com.gigha.nomina.domain.model.ValidationResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Validador de horas extra. Implementa NoveltyValidator para ser registrado
 * automáticamente en el NoveltyValidatorRegistry.
 * rawFields: [0]=employeeDoc, [1]=overtimeType, [2]=hoursAmount, [3]=reportDate
 */
public class OvertimeValidationService implements NoveltyValidator {

    @Override
    public String noveltyType() {
        return "OVERTIME";
    }

    @Override
    public ValidationResult validate(String[] rawFields) {
        return validate(
                rawFields.length > 0 ? rawFields[0] : null,
                rawFields.length > 1 ? rawFields[1] : null,
                rawFields.length > 2 ? rawFields[2] : null,
                rawFields.length > 3 ? rawFields[3] : null
        );
    }

    @Override
    public NoveltyEntry parse(String[] rawFields, String tenantId) {
        return new OvertimeEntry(
                rawFields[0].trim(),
                OvertimeType.valueOf(rawFields[1].trim().toUpperCase()),
                new BigDecimal(rawFields[2].trim().replace(",", ".")),
                LocalDate.parse(rawFields[3].trim()),
                tenantId
        );
    }

    public ValidationResult validate(String employeeDoc,
                                     String overtimeType,
                                     String hoursAmountRaw,
                                     String reportDateRaw) {
        List<String> errors = new ArrayList<>();

        if (employeeDoc == null || employeeDoc.isBlank()) {
            errors.add("DOCUMENTO_VACIO: El documento del empleado es obligatorio");
        }

        if (overtimeType == null || overtimeType.isBlank()) {
            errors.add("TIPO_VACIO: El tipo de hora extra es obligatorio");
        } else {
            try {
                OvertimeType.valueOf(overtimeType.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                errors.add("TIPO_INVALIDO: '" + overtimeType + "' no es un tipo permitido " +
                        "(HE_DIURNA, HE_NOCTURNA, HE_DOMINICAL, HE_FESTIVA)");
            }
        }

        if (hoursAmountRaw == null || hoursAmountRaw.isBlank()) {
            errors.add("HORAS_VACIAS: La cantidad de horas es obligatoria");
        } else {
            try {
                BigDecimal hours = new BigDecimal(hoursAmountRaw.trim().replace(",", "."));
                if (hours.compareTo(BigDecimal.ZERO) <= 0) {
                    errors.add("HORAS_NO_POSITIVAS: La cantidad de horas debe ser mayor a 0 (recibido: " + hours + ")");
                }
            } catch (NumberFormatException e) {
                errors.add("HORAS_NO_NUMERICAS: '" + hoursAmountRaw + "' no es un numero valido");
            }
        }

        if (reportDateRaw == null || reportDateRaw.isBlank()) {
            errors.add("FECHA_VACIA: La fecha de reporte es obligatoria");
        }

        return errors.isEmpty() ? ValidationResult.ok() : ValidationResult.fail(errors);
    }
}
