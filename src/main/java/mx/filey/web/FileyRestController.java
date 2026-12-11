package mx.filey.web;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import mx.filey.excepciones.FileyException;
import mx.filey.modelo.Editorial;
import mx.filey.modelo.EstadoStand;
import mx.filey.modelo.Pago;
import mx.filey.modelo.Reservacion;
import mx.filey.modelo.ResumenPagoEditorial;
import mx.filey.modelo.Stand;
import mx.filey.servicio.EditorialService;
import mx.filey.servicio.PagoService;
import mx.filey.servicio.ReservacionService;
import mx.filey.servicio.StandService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Segunda "vista": la misma logica, ahora expuesta por HTTP en formato JSON.
 * Demuestra la ventaja de las capas: los servicios y repositorios NO cambiaron para tener una vista web.
 * (En Spring "controller" significa esto: recibir peticiones HTTP. Por eso los antiguos
 * controladores de logica se llaman ahora "servicios".)
 */
@RestController
@RequestMapping("/api")
public class FileyRestController {
    private final StandService stands;
    private final EditorialService editoriales;
    private final ReservacionService reservaciones;
    private final PagoService pagos;

    public FileyRestController(StandService stands, EditorialService editoriales,
                               ReservacionService reservaciones, PagoService pagos) {
        this.stands = stands;
        this.editoriales = editoriales;
        this.reservaciones = reservaciones;
        this.pagos = pagos;
    }

    /** GET /api/stands  o  GET /api/stands?estado=DISPONIBLE */
    @GetMapping("/stands")
    public List<Stand> stands(@RequestParam(required = false) EstadoStand estado) {
        return estado == null ? stands.listar() : stands.listarPorEstado(estado);
    }

    @GetMapping("/editoriales")
    public List<Editorial> editoriales() {
        return editoriales.listar();
    }

    @GetMapping("/editoriales/pagadas")
    public List<ResumenPagoEditorial> editorialesPagadas() {
        return pagos.listarEditorialesPagadas();
    }

    @GetMapping("/editoriales/saldos-pendientes")
    public List<ResumenPagoEditorial> saldosPendientes() {
        return pagos.listarSaldosPendientes();
    }

    @GetMapping("/reservaciones")
    public List<Reservacion> reservaciones() {
        return reservaciones.listar();
    }

    @GetMapping("/pagos")
    public List<Pago> pagos() {
        return pagos.listar();
    }

    /** GET /api/pagos/mes/2026/12 */
    @GetMapping("/pagos/mes/{anio}/{mes}")
    public List<Pago> pagosPorMes(@PathVariable int anio, @PathVariable int mes) throws FileyException {
        return pagos.listarPorMes(anio, mes);
    }

    /**
     * POST /api/pagos  con JSON:  {"idPago":10,"idReservacion":3,"fechaPago":"2026-12-10","monto":500}
     * Pasa por las mismas validaciones que la consola (saldo, fecha limite, estado del stand).
     */
    @PostMapping("/pagos")
    public ResponseEntity<Pago> registrarPago(@RequestBody NuevoPago body) throws FileyException {
        Pago pago = pagos.crear(body.idPago(), body.idReservacion(), body.fechaPago(), body.monto());
        return ResponseEntity.created(URI.create("/api/pagos/" + pago.getIdPago())).body(pago);
    }

    /** Datos que llegan en el cuerpo del POST. */
    public record NuevoPago(int idPago, int idReservacion, LocalDate fechaPago, double monto) { }
}
