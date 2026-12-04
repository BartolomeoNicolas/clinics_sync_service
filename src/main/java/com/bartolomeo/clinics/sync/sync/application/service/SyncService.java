package com.bartolomeo.clinics.sync.sync.application.service;

import com.bartolomeo.clinics.sync.sync.domain.model.SyncError;
import com.bartolomeo.clinics.sync.sync.domain.model.SyncStatus;
import com.bartolomeo.clinics.sync.sync.domain.ports.in.GetSyncStatusUseCase;
import com.bartolomeo.clinics.sync.sync.domain.ports.in.ListSyncErrorsUseCase;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * La fachada del estado de la sincronizacion.
 *
 * <p>Es la unica puerta que el controller usa: los casos de uso se invocan
 * desde aca y no desde la capa web, que es la convencion del repo de referencia
 * del profesor.
 */
@Service
@RequiredArgsConstructor
public class SyncService {

    private final GetSyncStatusUseCase statusUseCase;
    private final ListSyncErrorsUseCase errorsUseCase;

    /** El estado de la copia local: hasta que version llega y si esta al dia. */
    public SyncStatus status() {
        return statusUseCase.status();
    }

    /** Los ultimos errores de sincronizacion. */
    public List<SyncError> recentErrors() {
        return errorsUseCase.recentErrors();
    }
}
