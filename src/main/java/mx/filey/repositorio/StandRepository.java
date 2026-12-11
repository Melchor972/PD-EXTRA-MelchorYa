package mx.filey.repositorio;

import java.util.List;
import mx.filey.modelo.EstadoStand;
import mx.filey.modelo.Stand;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Reemplaza a StandDAO (~90 lineas de JDBC). Es solo una INTERFAZ: Spring Data genera
 * la implementacion al arrancar. Por heredar de JpaRepository<Stand, String> ya tenemos:
 * findAll(), findById(id), existsById(id), save(stand), delete(stand), deleteById(id), count()...
 */
@Repository
public interface StandRepository extends JpaRepository<Stand, String> {

    /** "Query method": Spring traduce el NOMBRE del metodo a una consulta (ORDER BY idStand). */
    List<Stand> findAllByOrderByIdStandAsc();

    /**
     * HQL: se consulta sobre la CLASE Stand y su ATRIBUTO estado (no sobre la tabla/columna),
     * y el parametro es directamente un enum, no un String.
     */
    @Query("SELECT s FROM Stand s WHERE s.estado = :estado ORDER BY s.idStand")
    List<Stand> buscarPorEstado(@Param("estado") EstadoStand estado);
}
