package com.gigha.nomina.infrastructure.batch;

import com.gigha.nomina.infrastructure.multitenancy.TenantContext;
import org.springframework.core.task.TaskDecorator;

/**
 * Propaga el TenantContext del hilo HTTP al hilo del Job de Spring Batch.
 * Sin esto, TenantContext.get() en el ItemProcessor lanzaría IllegalStateException
 * porque el ThreadLocal no tiene valor en el thread del pool de Batch.
 */
public class TenantAwareTaskDecorator implements TaskDecorator {

    @Override
    public Runnable decorate(Runnable runnable) {
        String tenantId = TenantContext.get();
        return () -> {
            try {
                TenantContext.set(tenantId);
                runnable.run();
            } finally {
                TenantContext.clear();
            }
        };
    }
}
