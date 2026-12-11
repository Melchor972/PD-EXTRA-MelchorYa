package mx.filey.servicio;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import mx.filey.excepciones.FileyException;
import mx.filey.excepciones.PagoInvalidoException;
import mx.filey.excepciones.RegistroDuplicadoException;
import mx.filey.excepciones.RegistroNoEncontradoException;
import mx.filey.excepciones.ValidacionException;
import mx.filey.modelo.Configuracion;
import mx.filey.modelo.EstadoStand;
import mx.filey.modelo.Pago;
import mx.filey.modelo.Reservacion;
import mx.filey.modelo.ResumenPagoEditorial;
import mx.filey.modelo.ResumenReservacion;
import mx.filey.modelo.Stand;
import mx.filey.repositorio.PagoRepository;
import mx.filey.repositorio.ReservacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Antes: controlador.PagoController. Valida los abonos, aplica las reglas (saldo, fecha limite)
 * y mantiene sincronizado el estado del stand (RESERVADO <-> OCUPADO).
 */
@Service
@Transactional(rollbackFor = FileyException.class)
public class PagoService {
    private static final double TOLERANCIA = 0.005;   // evita errores de redondeo en doubles

    private final PagoRepository pagoRepository;
    private final ReservacionRepository reservacionRepository;
    private final Configuracion config;

    /** Spring inyecta los repositorios y la Configuracion definida con @Bean en FileyApplication. */
    public PagoService(PagoRepository pagoRepository, ReservacionRepository reservacionRepository,
                       Configuracion config) {
        this.pagoRepository = pagoRepository;
        this.reservacionRepository = reservacionRepository;
        this.config = config;
    }

    // ---------------- READ ----------------
    @Transactional(readOnly = true)
    public List<Pago> listar() {
        return pagoRepository.findAllByOrderByIdPagoAsc();
    }

    /** Lista de pagos realizados en un mes especifico. */
    @Transactional(readOnly = true)
    public List<Pago> listarPorMes(int anio, int mes) throws ValidacionException {
        if (mes < 1 || mes > 12) {
            throw new ValidacionException("El mes debe estar entre 1 y 12");
        }
        if (anio < 2000 || anio > 2100) {
            throw new ValidacionException("El anio no es valido");
        }
        LocalDate inicio = LocalDate.of(anio, mes, 1);
        return pagoRepository.listarEntreFechas(inicio, inicio.plusMonths(1));
    }

    /** Lista de pagos de UNA reservacion de UNA editorial especifica. */
    @Transactional(readOnly = true)
    public List<Pago> listarPorReservacion(String idEditorial, int idReservacion) throws FileyException {
        Reservacion r = exigirReservacion(idReservacion);
        if (!r.getEditorial().getIdEditorial().equals(idEditorial)) {
            throw new RegistroNoEncontradoException(
                    "reservacion " + idReservacion + " de la editorial", idEditorial);
        }
        return pagoRepository.listarPorReservacion(idReservacion);
    }

    @Transactional(readOnly = true)
    public double totalPagado(int idReservacion) {
        return pagoRepository.totalPagado(idReservacion);
    }

    /** Saldo pendiente = costo total de la reservacion - lo abonado. */
    @Transactional(readOnly = true)
    public double saldo(Reservacion r) {
        return r.getCostoTotal() - totalPagado(r.getIdReservacion());
    }

    /**
     * Totales por editorial. El HQL devuelve una fila por reservacion (costo y pagado);
     * aqui se agrupan por editorial con Streams, igual que hacia el GROUP BY externo del SQL original.
     */
    @Transactional(readOnly = true)
    public List<ResumenPagoEditorial> resumenPorEditorial() {
        Map<String, List<ResumenReservacion>> porEditorial = reservacionRepository.resumenPorReservacion()
                .stream()
                .collect(Collectors.groupingBy(ResumenReservacion::idEditorial,
                        LinkedHashMap::new, Collectors.toList()));

        List<ResumenPagoEditorial> lista = new ArrayList<>();
        porEditorial.forEach((idEditorial, reservaciones) -> lista.add(new ResumenPagoEditorial(
                idEditorial,
                reservaciones.get(0).nombre(),
                reservaciones.stream().mapToDouble(ResumenReservacion::costoTotal).sum(),
                reservaciones.stream().mapToDouble(ResumenReservacion::pagado).sum(),
                reservaciones.stream().mapToDouble(ResumenReservacion::saldoPendiente).sum())));
        return lista;
    }

    /** Editoriales que liquidaron todas sus reservaciones (100%, no solo el minimo). */
    @Transactional(readOnly = true)
    public List<ResumenPagoEditorial> listarEditorialesPagadas() {
        return resumenPorEditorial().stream().filter(r -> r.saldoPendiente() == 0).toList();
    }

    /** Editoriales con al menos una reservacion pendiente de liquidar. */
    @Transactional(readOnly = true)
    public List<ResumenPagoEditorial> listarSaldosPendientes() {
        return resumenPorEditorial().stream().filter(r -> r.saldoPendiente() > 0).toList();
    }

    // ---------------- CREATE ----------------
    public Pago crear(int idPago, int idReservacion, LocalDate fechaPago, double monto) throws FileyException {
        validar(idPago, fechaPago, monto);
        if (pagoRepository.existsById(idPago)) {
            throw new RegistroDuplicadoException("pago", idPago);
        }
        Reservacion r = exigirReservacion(idReservacion);
        validarReglasDePago(r, fechaPago, monto, totalPagado(idReservacion));
        Pago guardado = pagoRepository.save(new Pago(idPago, r, fechaPago, monto));
        sincronizarEstadoStand(r);
        return guardado;
    }

    // ---------------- UPDATE (fecha y monto) ----------------
    public void actualizar(int idPago, LocalDate fechaPago, double monto) throws FileyException {
        validar(idPago, fechaPago, monto);
        Pago existente = pagoRepository.findById(idPago)
                .orElseThrow(() -> new RegistroNoEncontradoException("pago", idPago));
        Reservacion r = existente.getReservacion();
        // el pago se evalua contra lo abonado SIN contar su propio monto anterior
        double pagadoSinEste = totalPagado(r.getIdReservacion()) - existente.getMonto();
        validarReglasDePago(r, fechaPago, monto, pagadoSinEste);
        existente.setFechaPago(fechaPago);        // sin save(): dirty checking
        existente.setMonto(monto);
        sincronizarEstadoStand(r);
    }

    // ---------------- DELETE ----------------
    public void eliminar(int idPago) throws FileyException {
        Pago existente = pagoRepository.findById(idPago)
                .orElseThrow(() -> new RegistroNoEncontradoException("pago", idPago));
        Reservacion r = existente.getReservacion();
        pagoRepository.delete(existente);
        sincronizarEstadoStand(r);
    }

    // ---------------- reglas internas ----------------
    private Reservacion exigirReservacion(int idReservacion) throws RegistroNoEncontradoException {
        return reservacionRepository.findById(idReservacion)
                .orElseThrow(() -> new RegistroNoEncontradoException("reservacion", idReservacion));
    }

    private void validar(int idPago, LocalDate fechaPago, double monto) throws ValidacionException {
        if (idPago <= 0) {
            throw new ValidacionException("El id del pago debe ser mayor a 0");
        }
        if (fechaPago == null) {
            throw new ValidacionException("La fecha del pago es obligatoria");
        }
        if (monto <= 0) {
            throw new ValidacionException("El monto del pago debe ser mayor a 0");
        }
    }

    /** Reglas: el pago no puede pasarse de la fecha limite ni exceder el saldo pendiente. */
    private void validarReglasDePago(Reservacion r, LocalDate fechaPago, double monto, double yaPagado)
            throws PagoInvalidoException {
        LocalDate limite = r.getFechaLimitePago();
        if (fechaPago.isAfter(limite)) {
            throw new PagoInvalidoException("El pago es posterior a la fecha limite (" + limite
                    + ") de la reservacion " + r.getIdReservacion());
        }
        double saldo = r.getCostoTotal() - yaPagado;
        if (monto > saldo + TOLERANCIA) {
            throw new PagoInvalidoException(String.format(
                    "El monto %.2f excede el saldo pendiente %.2f de la reservacion %d",
                    monto, saldo, r.getIdReservacion()));
        }
    }

    /**
     * Regla del sistema: al cubrir el porcentaje minimo el stand pasa de RESERVADO a OCUPADO;
     * si por un cambio/borrado de pago baja del minimo, regresa a RESERVADO.
     * Antes del SELECT de totalPagado, Hibernate envia a la BD los cambios pendientes (flush),
     * por eso el total ya incluye el pago recien guardado/modificado/borrado.
     */
    private void sincronizarEstadoStand(Reservacion r) {
        Stand stand = r.getStand();
        if (stand == null || r.getCostoTotal() <= 0) {
            return;
        }
        double porcentaje = totalPagado(r.getIdReservacion()) / r.getCostoTotal();
        boolean alcanzaMinimo = porcentaje + 1e-9 >= config.getPorcentajeMinimoOcupado();
        if (stand.getEstado() == EstadoStand.RESERVADO && alcanzaMinimo) {
            stand.setEstado(EstadoStand.OCUPADO);
        } else if (stand.getEstado() == EstadoStand.OCUPADO && !alcanzaMinimo) {
            stand.setEstado(EstadoStand.RESERVADO);
        }
    }
}
