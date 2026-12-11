package mx.filey.servicio;

import java.time.LocalDate;
import java.util.List;
import mx.filey.excepciones.ConflictoReservacionException;
import mx.filey.excepciones.FileyException;
import mx.filey.excepciones.RegistroDuplicadoException;
import mx.filey.excepciones.RegistroNoEncontradoException;
import mx.filey.excepciones.ValidacionException;
import mx.filey.modelo.Editorial;
import mx.filey.modelo.EstadoStand;
import mx.filey.modelo.Reservacion;
import mx.filey.modelo.Stand;
import mx.filey.repositorio.EditorialRepository;
import mx.filey.repositorio.PagoRepository;
import mx.filey.repositorio.ReservacionRepository;
import mx.filey.repositorio.StandRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Antes: controlador.ReservacionController. Coordina reservacion, stand, editorial y pago.
 *
 * Diferencia importante: crear una reservacion y cambiar el estado del stand ahora ocurren en
 * UNA SOLA TRANSACCION. Si algo falla a la mitad, no queda una reservacion con el stand sin actualizar.
 */
@Service
@Transactional(rollbackFor = FileyException.class)
public class ReservacionService {
    private final ReservacionRepository reservacionRepository;
    private final StandRepository standRepository;
    private final EditorialRepository editorialRepository;
    private final PagoRepository pagoRepository;

    public ReservacionService(ReservacionRepository reservacionRepository, StandRepository standRepository,
                              EditorialRepository editorialRepository, PagoRepository pagoRepository) {
        this.reservacionRepository = reservacionRepository;
        this.standRepository = standRepository;
        this.editorialRepository = editorialRepository;
        this.pagoRepository = pagoRepository;
    }

    // ---- READ ----
    @Transactional(readOnly = true)
    public List<Reservacion> listar() {
        return reservacionRepository.findAllByOrderByIdReservacionAsc();
    }

    // ---- CREATE ----
    /**
     * Solo se puede reservar un stand DISPONIBLE; al reservar, el stand pasa a RESERVADO.
     * El costo total de la reservacion es el precio del stand.
     */
    public Reservacion crear(int idReservacion, String idStand, String idEditorial,
                             LocalDate fechaReservacion, LocalDate vigenciaReserva,
                             LocalDate fechaLimitePago) throws FileyException {
        validar(idReservacion, idStand, idEditorial, fechaReservacion, vigenciaReserva, fechaLimitePago);
        if (reservacionRepository.existsById(idReservacion)) {
            throw new RegistroDuplicadoException("reservacion", idReservacion);
        }
        Stand stand = standRepository.findById(idStand)
                .orElseThrow(() -> new RegistroNoEncontradoException("stand", idStand));
        Editorial editorial = editorialRepository.findById(idEditorial)
                .orElseThrow(() -> new RegistroNoEncontradoException("editorial", idEditorial));
        if (stand.getEstado() != EstadoStand.DISPONIBLE) {
            throw new ConflictoReservacionException("El stand " + stand.getIdStand()
                    + " no esta disponible (estado actual: " + stand.getEstado() + ")");
        }
        if (stand.getPrecio() <= 0) {
            throw new ValidacionException("El stand " + stand.getIdStand() + " no tiene precio asignado");
        }
        Reservacion r = new Reservacion(idReservacion, stand, editorial, fechaReservacion,
                vigenciaReserva, stand.getPrecio(), fechaLimitePago);
        stand.setEstado(EstadoStand.RESERVADO);   // dirty checking: UPDATE automatico del stand
        return reservacionRepository.save(r);
    }

    // ---- UPDATE (vigencia y fecha limite de pago; stand, editorial y costo no cambian) ----
    public void actualizar(int idReservacion, LocalDate vigenciaReserva, LocalDate fechaLimitePago)
            throws FileyException {
        Reservacion r = exigirExistente(idReservacion);
        validarFechas(r.getFechaReservacion(), vigenciaReserva, fechaLimitePago);
        r.setVigenciaReserva(vigenciaReserva);    // sin save(): la entidad esta administrada
        r.setFechaLimitePago(fechaLimitePago);
    }

    // ---- DELETE ----
    /** Si tiene pagos no se borra; si no, el stand se libera (vuelve a DISPONIBLE). */
    public void eliminar(int idReservacion) throws FileyException {
        Reservacion r = exigirExistente(idReservacion);
        if (pagoRepository.countByReservacion_IdReservacion(idReservacion) > 0) {
            throw new ConflictoReservacionException("No se puede borrar la reservacion " + idReservacion
                    + ": tiene pagos registrados");
        }
        Stand stand = r.getStand();               // navegacion: ya no hace falta standDAO.obtenerPorId(...)
        reservacionRepository.delete(r);
        if (stand.getEstado() != EstadoStand.BLOQUEADO) {
            stand.setEstado(EstadoStand.DISPONIBLE);
        }
    }

    // ---- reglas internas ----
    private Reservacion exigirExistente(int idReservacion) throws RegistroNoEncontradoException {
        return reservacionRepository.findById(idReservacion)
                .orElseThrow(() -> new RegistroNoEncontradoException("reservacion", idReservacion));
    }

    private void validar(int idReservacion, String idStand, String idEditorial, LocalDate fechaReservacion,
                         LocalDate vigenciaReserva, LocalDate fechaLimitePago) throws ValidacionException {
        if (idReservacion <= 0) {
            throw new ValidacionException("El id de la reservacion debe ser mayor a 0");
        }
        if (idStand == null || idStand.isBlank() || idEditorial == null || idEditorial.isBlank()) {
            throw new ValidacionException("La reservacion necesita un stand y una editorial");
        }
        validarFechas(fechaReservacion, vigenciaReserva, fechaLimitePago);
    }

    private void validarFechas(LocalDate fechaReservacion, LocalDate vigenciaReserva,
                               LocalDate fechaLimitePago) throws ValidacionException {
        if (fechaReservacion == null) {
            throw new ValidacionException("La fecha de reservacion es obligatoria");
        }
        if (vigenciaReserva != null && vigenciaReserva.isBefore(fechaReservacion)) {
            throw new ValidacionException("La vigencia no puede ser anterior a la fecha de reservacion");
        }
        if (fechaLimitePago == null) {
            throw new ValidacionException("La fecha limite de pago es obligatoria");
        }
        if (fechaLimitePago.isBefore(fechaReservacion)) {
            throw new ValidacionException("La fecha limite de pago no puede ser anterior a la fecha de reservacion");
        }
    }
}
