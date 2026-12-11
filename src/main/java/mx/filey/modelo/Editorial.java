package mx.filey.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * MODELO + ENTIDAD: la misma clase de antes, pero "registrada" en Hibernate con anotaciones.
 * Hibernate ahora sabe que cada objeto Editorial es un renglon de la tabla editorial,
 * asi que ya no hace falta construir(ResultSet) ni ps.setString(...) a mano.
 */
@Entity
@Table(name = "editorial")
public class Editorial {

    @Id                                          // llave primaria (la asignamos nosotros, ej. "E-001")
    @Column(name = "id_editorial", length = 10)
    private String idEditorial;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(name = "correo_contacto", nullable = false, length = 60)
    private String correoContacto;

    /** JPA necesita un constructor sin argumentos para crear el objeto al leer de la BD. */
    protected Editorial() { }

    public Editorial(String idEditorial, String nombre, String correoContacto) {
        this.idEditorial = idEditorial;
        this.nombre = nombre;
        this.correoContacto = correoContacto;
    }

    public String getIdEditorial() { return idEditorial; }
    public String getNombre() { return nombre; }
    public String getCorreoContacto() { return correoContacto; }
}
