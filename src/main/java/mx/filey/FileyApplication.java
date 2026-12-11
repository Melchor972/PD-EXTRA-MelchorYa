package mx.filey;

import java.time.LocalDate;
import mx.filey.modelo.Configuracion;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * Punto de entrada. @SpringBootApplication hace tres cosas:
 *  1) busca clases anotadas (@Entity, @Repository, @Service, @Component, @RestController)
 *     dentro de mx.filey y sus subpaquetes;
 *  2) configura automaticamente la conexion, Hibernate y el servidor web a partir de
 *     application.properties;
 *  3) crea los objetos y los "inyecta" donde se necesitan (ya no hacemos new XController()).
 */
@SpringBootApplication
public class FileyApplication {

    public static void main(String[] args) {
        SpringApplication.run(FileyApplication.class, args);
    }

    /** Parametros del sistema (antes se creaban dentro del main). Spring los inyecta a quien los pida. */
    @Bean
    public Configuracion configuracion() {
        LocalDate hoy = LocalDate.now();
        return new Configuracion(
                500.0,              // costo por metro cuadrado
                hoy.plusDays(2),    // fecha limite por defecto para cubrir el costo
                0.50,               // porcentaje minimo para pasar de reserva a ocupado
                hoy.plusDays(5),    // fecha de pronto pago
                0.10);              // descuento por pronto pago
    }
}
