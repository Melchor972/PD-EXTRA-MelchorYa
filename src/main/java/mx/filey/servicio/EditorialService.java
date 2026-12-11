package mx.filey.servicio;

import java.util.List;
import mx.filey.excepciones.ConflictoReservacionException;
import mx.filey.excepciones.FileyException;
import mx.filey.excepciones.RegistroDuplicadoException;
import mx.filey.excepciones.RegistroNoEncontradoException;
import mx.filey.excepciones.ValidacionException;
import mx.filey.modelo.Editorial;
import mx.filey.repositorio.EditorialRepository;
import mx.filey.repositorio.ReservacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Antes: controlador.EditorialController. Valida, aplica reglas y lanza excepciones logicas. */
@Service
@Transactional(rollbackFor = FileyException.class)
public class EditorialService {
    private final EditorialRepository editorialRepository;
    private final ReservacionRepository reservacionRepository;

    public EditorialService(EditorialRepository editorialRepository,
                            ReservacionRepository reservacionRepository) {
        this.editorialRepository = editorialRepository;
        this.reservacionRepository = reservacionRepository;
    }

    // ---- READ ----
    @Transactional(readOnly = true)
    public List<Editorial> listar() {
        return editorialRepository.findAllByOrderByIdEditorialAsc();
    }

    // ---- CREATE ----
    public void crear(Editorial editorial) throws FileyException {
        validar(editorial);
        if (editorialRepository.existsById(editorial.getIdEditorial())) {
            throw new RegistroDuplicadoException("editorial", editorial.getIdEditorial());
        }
        editorialRepository.save(editorial);
    }

    // ---- UPDATE ----
    public void actualizar(Editorial editorial) throws FileyException {
        validar(editorial);
        if (!editorialRepository.existsById(editorial.getIdEditorial())) {
            throw new RegistroNoEncontradoException("editorial", editorial.getIdEditorial());
        }
        editorialRepository.save(editorial);
    }

    // ---- DELETE ----
    public void eliminar(String idEditorial) throws FileyException {
        if (!editorialRepository.existsById(idEditorial)) {
            throw new RegistroNoEncontradoException("editorial", idEditorial);
        }
        if (reservacionRepository.countByEditorial_IdEditorial(idEditorial) > 0) {
            throw new ConflictoReservacionException(
                    "No se puede borrar la editorial " + idEditorial + ": tiene reservaciones registradas");
        }
        editorialRepository.deleteById(idEditorial);
    }

    // ---- reglas internas ----
    private void validar(Editorial e) throws ValidacionException {
        if (e.getIdEditorial() == null || e.getIdEditorial().isBlank()) {
            throw new ValidacionException("El id de la editorial es obligatorio");
        }
        if (e.getNombre() == null || e.getNombre().isBlank()) {
            throw new ValidacionException("El nombre de la editorial es obligatorio");
        }
        if (e.getCorreoContacto() == null || !e.getCorreoContacto().contains("@")) {
            throw new ValidacionException("El correo de contacto no es valido");
        }
    }
}
