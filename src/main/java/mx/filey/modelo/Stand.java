package mx.filey.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * MODELO + ENTIDAD: datos de un stand. No contiene logica de negocio
 * (el calculo del precio vive en StandService).
 */
@Entity
@Table(name = "stand")
public class Stand {

    @Id
    @Column(name = "id_stand", length = 10)
    private String idStand;

    @Column(nullable = false, length = 10)
    private String dimensiones;

    @Column(name = "metros_cuadrados", nullable = false)
    private double metrosCuadrados;

    @Column(nullable = false)
    private double precio;

    /** Antes: rs.getString("estado") + EstadoStand.valueOf(...). Ahora Hibernate convierte texto <-> enum. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EstadoStand estado;

    protected Stand() { }

    public Stand(String idStand, String dimensiones, double metrosCuadrados,
                 double precio, EstadoStand estado) {
        this.idStand = idStand;
        this.dimensiones = dimensiones;
        this.metrosCuadrados = metrosCuadrados;
        this.precio = precio;
        this.estado = estado;
    }

    public String getIdStand() { return idStand; }
    public String getDimensiones() { return dimensiones; }
    public double getMetrosCuadrados() { return metrosCuadrados; }
    public double getPrecio() { return precio; }
    public EstadoStand getEstado() { return estado; }

    public void setPrecio(double precio) { this.precio = precio; }
    public void setEstado(EstadoStand estado) { this.estado = estado; }
}
