package com.gigha.nomina.domain.port;

import com.gigha.nomina.domain.model.OvertimeCsvRow;

import java.util.List;

/**
 * Puerto de salida para conectar con sistemas propios de los clientes.
 * Adaptadores concretos: REST, SFTP, mensaje (Kafka/RabbitMQ), etc.
 */
public interface ExternalClientPort {
    List<OvertimeCsvRow> fetchPendingRecords(String tenantId);
    void acknowledgeProcessed(String tenantId, List<String> processedIds);
}
