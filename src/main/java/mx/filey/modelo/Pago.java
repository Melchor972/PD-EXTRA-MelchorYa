package mx.filey.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

/**
 * MODELO + ENTIDAD: un pago parcial (abono) asociado a UNA reservacion.
 * La editorial se obtiene navegando: pago.getReservacion().getEditorial().
 */
@Entity
@Table(name = "pago")
public class Pago {

    @Id
    @Column(name = "id_pago")
    private Integer idPago;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_reservacion")
    private Reservacion reservacion;

    @Column(name = "fecha_pago", nullable = false)
    private LocalDate fechaPago;

    @Column(nullable = false)
    private double monto;

    protected Pago() { }

    public Pago(int idPago, Reservacion reservacion, LocalDate fechaPago, double monto) {
        this.idPago = idPago;
        this.reservacion = reservacion;
        this.fechaPago = fechaPago;
        this.monto = monto;
    }

    public Integer getIdPago() { return idPago; }
    public Reservacion getReservacion() { return reservacion; }
    public LocalDate getFechaPago() { return fechaPago; }
    public double getMonto() { return monto; }

    public void setFechaPago(LocalDate fechaPago) { this.fechaPago = fechaPago; }
    public void setMonto(double monto) { this.monto = monto; }
}
