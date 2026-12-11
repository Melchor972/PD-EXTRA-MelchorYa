package mx.filey.servicio;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import mx.filey.modelo.Configuracion;
import mx.filey.modelo.Editorial;
import mx.filey.modelo.EstadoStand;
import mx.filey.modelo.Reservacion;
import mx.filey.modelo.Stand;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Antes: controlador.NotificacionController. DEVUELVE los avisos como texto; la Vista los imprime.
 *
 * Aqui se nota la ventaja de las relaciones entre objetos: antes, por cada reservacion se llamaba
 * a standController.buscarPorId(...) y editorialController.buscarPorId(...) (consultas extra).
 * Ahora basta con r.getStand() y r.getEditorial().
 */
@Service
@Transactional(readOnly = true)
public class NotificacionService {
    private static final int DIAS_AVISO_RESERVA = 2;
    private static final int DIAS_AVISO_COSTO = 3;

    private final ReservacionService reservacionService;
    private final PagoService pagoService;

    public NotificacionService(ReservacionService reservacionService, PagoService pagoService) {
        this.reservacionService = reservacionService;
        this.pagoService = pagoService;
    }

    /** 1. Reservas a punto de vencer (o ya vencidas) de stands en estado RESERVADO. */
    public List<String> verificarVencimientoReservas() {
        LocalDate hoy = LocalDate.now();
        List<String> avisos = new ArrayList<>();
        for (Reservacion r : reservacionService.listar()) {
            Stand stand = r.getStand();
            LocalDate vigencia = r.getVigenciaReserva();
            if (stand.getEstado() != EstadoStand.RESERVADO || vigencia == null) {
                continue;
            }
            if (vigencia.minusDays(DIAS_AVISO_RESERVA).isBefore(hoy)) {
                Editorial ed = r.getEditorial();
                String estado = vigencia.isBefore(hoy) ? "YA VENCIO el " : "esta a punto de vencer el ";
                avisos.add("[ALERTA] La editorial " + ed.getNombre()
                        + " (Correo: " + ed.getCorreoContacto() + ") tiene su reserva del stand "
                        + stand.getIdStand() + " que " + estado + vigencia);
            }
        }
        return avisos;
    }

    /** 2. Pronto pago: avisa a las editoriales con reserva pendiente mientras aun aplique el descuento. */
    public List<String> verificarProntoPago(Configuracion config) {
        LocalDate hoy = LocalDate.now();
        List<String> avisos = new ArrayList<>();
        if (hoy.isAfter(config.getFechaProntoPago())) {
            avisos.add("[AVISO] El periodo de pronto pago ha finalizado.");
            return avisos;
        }
        for (Reservacion r : reservacionService.listar()) {
            if (r.getStand().getEstado() == EstadoStand.RESERVADO) {
                avisos.add("[AVISO] Editorial " + r.getEditorial().getNombre()
                        + ": aun aplica descuento del " + (int) (config.getDescuentoProntoPago() * 100)
                        + "% por pronto pago antes del " + config.getFechaProntoPago());
            }
        }
        return avisos;
    }

    /** 3. Reservaciones con saldo pendiente cuya fecha limite de pago esta por vencer (o ya vencio). */
    public List<String> verificarFechaLimiteCosto() {
        LocalDate hoy = LocalDate.now();
        List<String> avisos = new ArrayList<>();
        for (Reservacion r : reservacionService.listar()) {
            double saldo = pagoService.saldo(r);
            if (saldo > 0.005 && r.getFechaLimitePago().minusDays(DIAS_AVISO_COSTO).isBefore(hoy)) {
                avisos.add(String.format("[URGENTE] Editorial %s: faltan $%.2f de la reservacion %d "
                        + "(stand %s); la fecha limite para cubrir el costo es el %s",
                        r.getEditorial().getNombre(), saldo, r.getIdReservacion(),
                        r.getStand().getIdStand(), r.getFechaLimitePago()));
            }
        }
        return avisos;
    }
}
