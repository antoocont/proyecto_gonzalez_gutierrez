package com.panalsuite.mobile.notifications

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.panalsuite.mobile.PanalSuiteApp

/**
 * Obtiene el notificador desde la Application al crear un ViewModel.
 * En las pruebas unitarias no hay Application, así que se usa la versión vacía.
 */
fun CreationExtras.ticketNotifier(): TicketEventNotifier =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as? PanalSuiteApp)
        ?.container?.ticketNotifier
        ?: TicketEventNotifier.None
