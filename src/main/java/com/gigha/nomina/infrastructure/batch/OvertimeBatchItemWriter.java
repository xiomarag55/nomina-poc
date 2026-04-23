package com.gigha.nomina.infrastructure.batch;

import com.gigha.nomina.domain.model.OvertimeEntry;
import com.gigha.nomina.domain.model.RejectedOvertimeEntry;
import com.gigha.nomina.domain.port.OvertimeRepository;
import com.gigha.nomina.domain.port.RejectedOvertimeRepository;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;

import java.util.List;

/**
 * Enruta cada ProcessedEntry al repositorio correcto.
 * Agrupa por tipo dentro del chunk para hacer un saveAll por lote (eficiente en BD).
 */
public class OvertimeBatchItemWriter implements ItemWriter<ProcessedEntry> {

    private final OvertimeRepository overtimeRepository;
    private final RejectedOvertimeRepository rejectedRepository;

    public OvertimeBatchItemWriter(OvertimeRepository overtimeRepository,
                                   RejectedOvertimeRepository rejectedRepository) {
        this.overtimeRepository = overtimeRepository;
        this.rejectedRepository = rejectedRepository;
    }

    @Override
    public void write(Chunk<? extends ProcessedEntry> chunk) {
        List<OvertimeEntry> valid = chunk.getItems().stream()
                .filter(e -> e instanceof ProcessedEntry.Valid)
                .map(e -> ((ProcessedEntry.Valid) e).entry())
                .toList();

        List<RejectedOvertimeEntry> rejected = chunk.getItems().stream()
                .filter(e -> e instanceof ProcessedEntry.Rejected)
                .map(e -> ((ProcessedEntry.Rejected) e).entry())
                .toList();

        if (!valid.isEmpty()) overtimeRepository.saveAll(valid);
        if (!rejected.isEmpty()) rejectedRepository.saveAll(rejected);
    }
}
