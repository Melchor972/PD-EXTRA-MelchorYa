package mx.filey.servicio;

import java.util.List;
import mx.filey.excepciones.ConflictoReservacionException;
import mx.filey.excepciones.FileyException;
import mx.filey.excepciones.RegistroDuplicadoException;
import mx.filey.excepciones.RegistroNoEncontradoException;
import mx.filey.excepciones.ValidacionException;
import mx.filey.modelo.Configuracion;
import mx.filey.modelo.EstadoStand;
import mx.filey.modelo.Stand;
import mx.filey.repositorio.ReservacionRepository;
import mx.filey.repositorio.StandRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Antes: controlador.StandController. Mismas reglas de negocio y mismas excepciones;
 * lo que cambia es que en lugar de "new StandDAO()" recibe los repositorios por el constructor
 * (inyeccion de dependencias) y ya no lanza SQLException.
 *
 * @Transactional: cada metodo publico corre en una transaccion; si se lanza una FileyException
 * se hace rollback de todo lo que se haya cambiado en ese metodo.
 */
@Service
@Transactional(rollbackFor = FileyException.class)
public class StandService {
    private final StandRepository standRepository;
    private final ReservacionRepository reservacionRepository;

    public StandService(StandRepository standRepository, ReservacionRepository reservacionRepository) {
        this.standRepository = standRepository;
        this.reservacionRepository = reservacionRepository;
    }

    // ---- READ ----
    @Transactional(readOnly = true)
    public List<Stand> listar() {
        return standRepository.findAllByOrderByIdStandAsc();
    }

    @Transactional(readOnly = true)
    public List<Stand> listarPorEstado(EstadoStand estado) {
        return standRepository.buscarPorEstado(estado);
    }

    /** Regla de negocio: precio = metros cuadrados x costo por metro cuadrado. */
    public double calcularPrecio(Stand stand, Configuracion config) {
        return stand.getMetrosCuadrados() * config.getCostoPorMetroCuadrado();
    }

    // ---- CREATE ----
    public void crear(Stand stand) throws FileyException {
        validar(stand);
        if (standRepository.existsById(stand.getIdStand())) {
            throw new RegistroDuplicadoException("stand", stand.getIdStand());
        }
        standRepository.save(stand);              // antes: INSERT + 5 ps.setXxx(...)
    }

    // ---- UPDATE ----
    public void actualizar(Stand stand) throws FileyException {
        validar(stand);
        exigirExistente(stand.getIdStand());
        standRepository.save(stand);              // con un id que ya existe, save() hace UPDATE
    }

    /**
     * Cambio de estado. Observa que NO se llama a save(): el stand lo leyo Hibernate dentro de
     * esta transaccion, asi que esta "administrado" y al terminar el metodo Hibernate detecta
     * que cambio y genera el UPDATE solo (dirty checking).
     */
    public void cambiarEstado(String idStand, EstadoStand nuevoEstado) throws FileyException {
        Stand stand = exigirExistente(idStand);
        stand.setEstado(nuevoEstado);
    }

    // ---- DELETE ----
    public void eliminar(String idStand) throws FileyException {
        exigirExistente(idStand);
        if (reservacionRepository.countByStand_IdStand(idStand) > 0) {
            throw new ConflictoReservacionException(
                    "No se puede borrar el stand " + idStand + ": tiene reservaciones registradas");
        }
        standRepository.deleteById(idStand);
    }

    // ---- reglas internas ----
    private Stand exigirExistente(String idStand) throws RegistroNoEncontradoException {
        return standRepository.findById(idStand)
                .orElseThrow(() -> new RegistroNoEncontradoException("stand", idStand));
    }

    private void validar(Stand s) throws ValidacionException {
        if (s.getIdStand() == null || s.getIdStand().isBlank()) {
            throw new ValidacionException("El id del stand es obligatorio");
        }
        if (s.getDimensiones() == null || s.getDimensiones().isBlank()) {
            throw new ValidacionException("Las dimensiones del stand son obligatorias");
        }
        if (s.getMetrosCuadrados() <= 0) {
            throw new ValidacionException("Los metros cuadrados deben ser mayores a 0");
        }
        if (s.getPrecio() < 0) {
            throw new ValidacionException("El precio no puede ser negativo");
        }
        if (s.getEstado() == null) {
            throw new ValidacionException("El estado del stand es obligatorio");
        }
    }
}
