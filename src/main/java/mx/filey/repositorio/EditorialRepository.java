package mx.filey.repositorio;

import java.util.List;
import mx.filey.modelo.Editorial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Reemplaza a EditorialDAO. El CRUD completo lo hereda de JpaRepository. */
@Repository
public interface EditorialRepository extends JpaRepository<Editorial, String> {

    List<Editorial> findAllByOrderByIdEditorialAsc();
}
