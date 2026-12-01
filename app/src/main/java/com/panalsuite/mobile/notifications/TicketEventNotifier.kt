package com.panalsuite.mobile.notifications

import com.panalsuite.mobile.domain.model.TicketStatus

/**
 * Avisa al usuario de eventos de sus tickets. Los ViewModels dependen de esta interfaz
 * y no de Android, así se pueden probar sin dispositivo.
 */
interface TicketEventNotifier {

    fun ticketCreated(ticketId: Long, title: String)

    fun ticketStatusChanged(ticketId: Long, title: String, status: TicketStatus)

    /** Implementación vacía: se usa por defecto y en las pruebas unitarias. */
    object None : TicketEventNotifier {
        override fun ticketCreated(ticketId: Long, title: String) = Unit
        override fun ticketStatusChanged(ticketId: Long, title: String, status: TicketStatus) = Unit
    }
}
