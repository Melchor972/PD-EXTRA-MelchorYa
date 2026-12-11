package mx.filey.repositorio;

import java.util.List;
import mx.filey.modelo.Reservacion;
import mx.filey.modelo.ResumenReservacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

/** Reemplaza a ReservacionDAO. */
@Repository
public interface ReservacionRepository extends JpaRepository<Reservacion, Integer> {

    List<Reservacion> findAllByOrderByIdReservacionAsc();

    /** Query method que NAVEGA la relacion: reservacion.stand.idStand  (antes: COUNT(*) ... WHERE id_stand = ?). */
    long countByStand_IdStand(String idStand);

    long countByEditorial_IdEditorial(String idEditorial);

    /**
     * HQL para el resumen de pagos: una fila por reservacion con su costo y lo pagado.
     *  - "JOIN r.editorial e": se une siguiendo el ATRIBUTO de la clase, sin escribir la condicion ON.
     *  - "LEFT JOIN Pago p ON p.reservacion = r": se comparan OBJETOS, no ids.
     *  - "SELECT new ...": Hibernate entrega objetos ResumenReservacion, sin armar nada a mano.
     * El agrupado por editorial se hace despues en PagoService con Streams.
     */
    @Query("""
            SELECT new mx.filey.modelo.ResumenReservacion(
                       e.idEditorial, e.nombre, r.idReservacion, r.costoTotal, COALESCE(SUM(p.monto), 0.0))
            FROM Reservacion r
                 JOIN r.editorial e
                 LEFT JOIN Pago p ON p.reservacion = r
            GROUP BY e.idEditorial, e.nombre, r.idReservacion, r.costoTotal
            ORDER BY e.idEditorial, r.idReservacion
            """)
    List<ResumenReservacion> resumenPorReservacion();
}
