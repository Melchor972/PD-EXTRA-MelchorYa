package mx.filey.repositorio;

import java.time.LocalDate;
import java.util.List;
import mx.filey.modelo.Pago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/** Reemplaza a PagoDAO (~170 lineas de JDBC). */
@Repository
public interface PagoRepository extends JpaRepository<Pago, Integer> {

    List<Pago> findAllByOrderByIdPagoAsc();

    long countByReservacion_IdReservacion(Integer idReservacion);

    /** HQL: "p.reservacion.idReservacion" navega del pago a su reservacion. */
    @Query("SELECT p FROM Pago p WHERE p.reservacion.idReservacion = :id ORDER BY p.fechaPago, p.idPago")
    List<Pago> listarPorReservacion(@Param("id") Integer idReservacion);

    /** Pagos en [inicio, fin): el parametro es un LocalDate, sin convertir a java.sql.Date. */
    @Query("SELECT p FROM Pago p WHERE p.fechaPago >= :inicio AND p.fechaPago < :fin ORDER BY p.fechaPago, p.idPago")
    List<Pago> listarEntreFechas(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);

    /** Suma de los abonos de una reservacion (0 si no tiene). */
    @Query("SELECT COALESCE(SUM(p.monto), 0.0) FROM Pago p WHERE p.reservacion.idReservacion = :id")
    Double totalPagado(@Param("id") Integer idReservacion);
}
