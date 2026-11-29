package com.panalsuite.ticketservice.config;

import com.panalsuite.ticketservice.model.Comment;
import com.panalsuite.ticketservice.model.Priority;
import com.panalsuite.ticketservice.model.Ticket;
import com.panalsuite.ticketservice.model.TicketCategory;
import com.panalsuite.ticketservice.model.TicketHistory;
import com.panalsuite.ticketservice.model.TicketStatus;
import com.panalsuite.ticketservice.repository.TicketRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final long HOUR_MS = 60L * 60 * 1000;
    private static final long DAY_MS = 24 * HOUR_MS;

    private static final long CAMILA = 1L;
    private static final long JAVIERA = 2L;
    private static final long DIEGO = 3L;
    private static final long VALENTINA = 4L;
    private static final long MATIAS = 5L;

    private final TicketRepository ticketRepository;
    private final Clock clock;

    public DataSeeder(TicketRepository ticketRepository, Clock clock) {
        this.ticketRepository = ticketRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (ticketRepository.count() > 0) {
            return;
        }
        long now = clock.millis();

        Ticket pos = seed("POS de la caja 3 no enciende",
                "La caja 3 no responde al presionar el botón de encendido desde la apertura.",
                TicketCategory.STORE, Priority.HIGH, TicketStatus.IN_PROGRESS, "Tienda Maipú",
                CAMILA, DIEGO, now - 2 * DAY_MS, now - DAY_MS);
        pos.addHistory(new TicketHistory(CAMILA, "Ticket creado", now - 2 * DAY_MS));
        pos.addHistory(new TicketHistory(DIEGO, "Estado cambiado de Abierto a En curso", now - DAY_MS));
        pos.addComment(new Comment(DIEGO, "Revisando el cable de poder y la fuente de la caja.", now - DAY_MS - 2 * HOUR_MS));
        pos.addComment(new Comment(CAMILA, "Gracias, la caja sigue apagada. Hoy atendemos con las otras dos.", now - DAY_MS));

        Ticket network = seed("Sin conexión a internet en la sucursal",
                "Desde las 9:00 no hay red Wi-Fi ni cableada y no se pueden validar recetas.",
                TicketCategory.INFRASTRUCTURE, Priority.CRITICAL, TicketStatus.OPEN, "Farmacia Providencia",
                JAVIERA, null, now - 3 * HOUR_MS, now - 3 * HOUR_MS);

        Ticket invoice = seed("Error al emitir boleta electrónica",
                "Al cerrar la venta aparece un error de conexión con el servicio de boletas.",
                TicketCategory.STORE, Priority.MEDIUM, TicketStatus.ON_HOLD, "Tienda Maipú",
                CAMILA, DIEGO, now - 4 * DAY_MS, now - 2 * DAY_MS);
        invoice.addHistory(new TicketHistory(DIEGO, "Estado cambiado de En curso a En espera", now - 2 * DAY_MS));
        invoice.addComment(new Comment(DIEGO, "Esperando respuesta del proveedor del servicio de boletas.", now - 2 * DAY_MS));

        Ticket supplier = seed("Pedido de proveedor sin confirmar",
                "El pedido de reposición figura pendiente hace tres días sin respuesta.",
                TicketCategory.SUPPLIER, Priority.LOW, TicketStatus.RESOLVED, "Bodega Quilicura",
                JAVIERA, DIEGO, now - 5 * DAY_MS, now - DAY_MS);
        supplier.addHistory(new TicketHistory(DIEGO, "Estado cambiado de En curso a Resuelto", now - DAY_MS));
        supplier.addComment(new Comment(DIEGO, "El proveedor confirmó el pedido por correo.", now - DAY_MS));

        Ticket fridge = seed("Refrigerador de farmacia con falla de temperatura",
                "El refrigerador de medicamentos marca sobre 10 grados desde la mañana.",
                TicketCategory.PHARMACY, Priority.CRITICAL, TicketStatus.IN_PROGRESS, "Farmacia Providencia",
                JAVIERA, VALENTINA, now - DAY_MS, now - 5 * HOUR_MS);
        fridge.addHistory(new TicketHistory(MATIAS, "Responsable asignado", now - DAY_MS));
        fridge.addComment(new Comment(VALENTINA, "Técnico en camino a la farmacia para revisar el compresor.", now - 5 * HOUR_MS));

        Ticket access = seed("Solicitud de acceso al sistema de inventario",
                "Se requiere acceso de consulta al inventario para una nueva jefa de turno.",
                TicketCategory.INTERNAL_SUPPORT, Priority.LOW, TicketStatus.OPEN, "Oficina Central",
                CAMILA, null, now - DAY_MS, now - DAY_MS);

        Ticket printer = seed("Impresora de etiquetas sin tinta",
                "La impresora de etiquetas de precios dejó de imprimir.",
                TicketCategory.STORE, Priority.MEDIUM, TicketStatus.CLOSED, "Tienda Maipú",
                CAMILA, DIEGO, now - 7 * DAY_MS, now - 5 * DAY_MS);
        printer.addHistory(new TicketHistory(DIEGO, "Estado cambiado de Resuelto a Cerrado", now - 5 * DAY_MS));
        printer.addComment(new Comment(DIEGO, "Se reemplazó el rollo de etiquetas y la impresora funciona.", now - 5 * DAY_MS));

        ticketRepository.saveAll(List.of(pos, network, invoice, supplier, fridge, access, printer));
    }

    private Ticket seed(String title, String description, TicketCategory category, Priority priority,
                        TicketStatus status, String branch, Long requesterId, Long assigneeId,
                        long createdAt, long updatedAt) {
        Ticket ticket = new Ticket(title, description, category, priority, branch, requesterId, createdAt);
        ticket.setStatus(status);
        ticket.setAssigneeId(assigneeId);
        ticket.setUpdatedAt(updatedAt);
        return ticket;
    }
}