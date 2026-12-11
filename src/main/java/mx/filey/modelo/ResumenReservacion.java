package mx.filey.modelo;

/**
 * Resultado de una consulta HQL (no es tabla ni entidad): cuanto cuesta y cuanto se ha
 * pagado de UNA reservacion. Hibernate lo construye directamente con
 * "SELECT new mx.filey.modelo.ResumenReservacion(...)".
 */
public record ResumenReservacion(String idEditorial, String nombre, Integer idReservacion,
                                 Double costoTotal, Double pagado) {

    /** Igual que el CASE WHEN del SQL original: nunca un saldo negativo. */
    public double saldoPendiente() {
        double saldo = costoTotal - pagado;
        return saldo > 0.005 ? saldo : 0;
    }
}
