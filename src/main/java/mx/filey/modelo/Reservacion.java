package mx.filey.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

/**
 * MODELO + ENTIDAD: una reservacion une una Editorial con un Stand.
 *
 * CAMBIO CLAVE respecto a JDBC: antes guardabamos solo los ids (String idStand, String idEditorial)
 * y para saber el nombre de la editorial habia que hacer otra consulta. Ahora la reservacion
 * tiene REFERENCIAS A OBJETOS (Stand stand, Editorial editorial): Hibernate hace el JOIN por nosotros
 * y podemos navegar  reservacion.getEditorial().getNombre().
 *
 * Lo ya pagado NO se guarda aqui: se calcula sumando los pagos.
 */
@Entity
@Table(name = "reservacion")
public class Reservacion {

    @Id
    @Column(name = "id_reservacion")
    private Integer idReservacion;

    /** Muchas reservaciones -> un stand. La columna FK sigue siendo id_stand. (Por defecto se carga de inmediato.) */
    @ManyToOne(optional = false)
    @JoinColumn(name = "id_stand")
    private Stand stand;

    /** Muchas reservaciones -> una editorial. */
    @ManyToOne(optional = false)
    @JoinColumn(name = "id_editorial")
    private Editorial editorial;

    @Column(name = "fecha_reservacion", nullable = false)
    private LocalDate fechaReservacion;

    @Column(name = "vigencia_reserva")             // puede ser null (stand ya ocupado)
    private LocalDate vigenciaReserva;

    @Column(name = "costo_total", nullable = false)
    private double costoTotal;

    @Column(name = "fecha_limite_pago", nullable = false)
    private LocalDate fechaLimitePago;

    protected Reservacion() { }

    public Reservacion(int idReservacion, Stand stand, Editorial editorial,
                       LocalDate fechaReservacion, LocalDate vigenciaReserva,
                       double costoTotal, LocalDate fechaLimitePago) {
        this.idReservacion = idReservacion;
        this.stand = stand;
        this.editorial = editorial;
        this.fechaReservacion = fechaReservacion;
        this.vigenciaReserva = vigenciaReserva;
        this.costoTotal = costoTotal;
        this.fechaLimitePago = fechaLimitePago;
    }

    public Integer getIdReservacion() { return idReservacion; }
    public Stand getStand() { return stand; }
    public Editorial getEditorial() { return editorial; }
    public LocalDate getFechaReservacion() { return fechaReservacion; }
    public LocalDate getVigenciaReserva() { return vigenciaReserva; }
    public double getCostoTotal() { return costoTotal; }
    public LocalDate getFechaLimitePago() { return fechaLimitePago; }

    public void setVigenciaReserva(LocalDate vigenciaReserva) { this.vigenciaReserva = vigenciaReserva; }
    public void setFechaLimitePago(LocalDate fechaLimitePago) { this.fechaLimitePago = fechaLimitePago; }
}
