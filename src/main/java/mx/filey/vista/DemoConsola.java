package mx.filey.vista;

import java.time.LocalDate;
import mx.filey.excepciones.FileyException;
import mx.filey.modelo.Configuracion;
import mx.filey.modelo.Editorial;
import mx.filey.modelo.EstadoStand;
import mx.filey.modelo.Stand;
import mx.filey.servicio.EditorialService;
import mx.filey.servicio.NotificacionService;
import mx.filey.servicio.PagoService;
import mx.filey.servicio.ReservacionService;
import mx.filey.servicio.StandService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

/**
 * Antes: Main.java. Spring ejecuta run() automaticamente al terminar de arrancar.
 * Hace exactamente la misma demo que el proyecto JDBC (listas, CRUD, errores, pagos,
 * resumenes y notificaciones) para poder comparar la salida.
 *
 * Ya no se hace "new StandController()", etc.: Spring crea los servicios y los pasa al constructor.
 */
@Component
public class DemoConsola implements CommandLineRunner {

    /** Una operacion de la demo; puede lanzar errores logicos. */
    private interface Operacion {
        void ejecutar() throws FileyException;
    }

    private final ConsolaVista vista;
    private final Configuracion config;
    private final StandService stands;
    private final EditorialService editoriales;
    private final ReservacionService reservaciones;
    private final PagoService pagos;
    private final NotificacionService notificaciones;

    public DemoConsola(ConsolaVista vista, Configuracion config, StandService stands,
                       EditorialService editoriales, ReservacionService reservaciones,
                       PagoService pagos, NotificacionService notificaciones) {
        this.vista = vista;
        this.config = config;
        this.stands = stands;
        this.editoriales = editoriales;
        this.reservaciones = reservaciones;
        this.pagos = pagos;
        this.notificaciones = notificaciones;
    }

    @Override
    public void run(String... args) {
        vista.mostrarTitulo("SISTEMA ADMINISTRATIVO FILEY (Spring Boot + JPA/Hibernate)");
        vista.mostrarMensaje("[OK] Hibernate creo las tablas a partir de las entidades y cargo data.sql");
        vista.mostrarMensaje("");

        try {
            // READ: listas iniciales de las cuatro tablas
            vista.mostrarTitulo("LISTAS INICIALES (READ)");
            mostrarListas();

            // CREATE / UPDATE / DELETE + errores logicos
            demostrarCrud();
            demostrarPagos();

            // Listas finales (deben quedar igual que al inicio)
            vista.mostrarTitulo("LISTAS DESPUES DE LAS OPERACIONES");
            mostrarListas();

            vista.mostrarResumenEditoriales("EDITORIALES QUE CUMPLIERON SU PAGO",
                    pagos.listarEditorialesPagadas());
            vista.mostrarResumenEditoriales("SALDOS PENDIENTES POR EDITORIAL",
                    pagos.listarSaldosPendientes());

            // Notificaciones
            vista.mostrarAvisos("VENCIMIENTO DE RESERVAS", notificaciones.verificarVencimientoReservas());
            vista.mostrarAvisos("PRONTO PAGO", notificaciones.verificarProntoPago(config));
            vista.mostrarAvisos("FECHA LIMITE DE COSTO (SALDOS PENDIENTES)",
                    notificaciones.verificarFechaLimiteCosto());

            vista.mostrarTitulo("API WEB EN EJECUCION");
            vista.mostrarMensaje("http://localhost:8080/api/stands   (tambien ?estado=DISPONIBLE)");
            vista.mostrarMensaje("http://localhost:8080/api/editoriales/saldos-pendientes");
            vista.mostrarMensaje("http://localhost:8080/h2-console   (JDBC URL: jdbc:h2:mem:filey)");
            vista.mostrarMensaje("Ctrl + C para detener.");
        } catch (DataAccessException e) {
            // Spring convierte las SQLException en DataAccessException (no checada)
            vista.mostrarError("Fallo la ejecucion del sistema", e);
        }
    }

    private void mostrarListas() {
        vista.mostrarStands(stands.listar());
        vista.mostrarEditoriales(editoriales.listar());
        vista.mostrarReservaciones(reservaciones.listar());
        vista.mostrarPagos("PAGOS", pagos.listar());
    }

    private void demostrarCrud() {
        LocalDate hoy = LocalDate.now();
        vista.mostrarTitulo("CRUD DE EDITORIALES, STANDS Y RESERVACIONES");

        // ---- Editorial ----
        probar("CREATE editorial E-004", () ->
                editoriales.crear(new Editorial("E-004", "Ediciones del Sureste", "info@sureste.com")));
        probar("CREATE editorial E-004 otra vez (id duplicado)", () ->
                editoriales.crear(new Editorial("E-004", "Repetida", "x@x.com")));
        probar("CREATE editorial con correo invalido", () ->
                editoriales.crear(new Editorial("E-005", "Sin correo valido", "correo-malo")));
        probar("UPDATE editorial E-004 (nuevo correo)", () ->
                editoriales.actualizar(new Editorial("E-004", "Ediciones del Sureste", "ventas@sureste.com")));
        probar("UPDATE editorial E-999 (no existe)", () ->
                editoriales.actualizar(new Editorial("E-999", "Fantasma", "f@f.com")));

        // ---- Stand ----
        Stand nuevo = new Stand("S-06", "3x3", 9.0, 0, EstadoStand.DISPONIBLE);
        nuevo.setPrecio(stands.calcularPrecio(nuevo, config));
        probar("CREATE stand S-06", () -> stands.crear(nuevo));
        probar("CREATE stand con metros negativos", () ->
                stands.crear(new Stand("S-07", "3x3", -4.0, 0, EstadoStand.DISPONIBLE)));
        probar("UPDATE estado del stand S-04: BLOQUEADO -> DISPONIBLE", () ->
                stands.cambiarEstado("S-04", EstadoStand.DISPONIBLE));
        probar("UPDATE estado del stand S-04: vuelve a BLOQUEADO", () ->
                stands.cambiarEstado("S-04", EstadoStand.BLOQUEADO));

        // ---- Reservacion (el costo total sale del precio del stand) ----
        probar("CREATE reservacion 4: stand S-06 para E-004", () ->
                reservaciones.crear(4, "S-06", "E-004", hoy, hoy.plusDays(7), hoy.plusDays(30)));
        probar("CREATE reservacion 5 sobre S-06 (ya reservado: conflicto)", () ->
                reservaciones.crear(5, "S-06", "E-001", hoy, hoy.plusDays(7), hoy.plusDays(30)));
        probar("CREATE reservacion 6 sobre S-04 (bloqueado: conflicto)", () ->
                reservaciones.crear(6, "S-04", "E-001", hoy, hoy.plusDays(7), hoy.plusDays(30)));
        probar("CREATE reservacion 1 (id duplicado)", () ->
                reservaciones.crear(1, "S-03", "E-001", hoy, hoy.plusDays(7), hoy.plusDays(30)));
        probar("UPDATE reservacion 4 (nueva fecha limite de pago)", () ->
                reservaciones.actualizar(4, hoy.plusDays(7), hoy.plusDays(40)));
        probar("UPDATE reservacion 99 (no existe)", () ->
                reservaciones.actualizar(99, hoy.plusDays(7), hoy.plusDays(40)));

        // ---- DELETE (se limpia lo creado y se prueban los conflictos) ----
        probar("DELETE editorial E-004 (tiene reservaciones: conflicto)", () -> editoriales.eliminar("E-004"));
        probar("DELETE stand S-06 (tiene reservaciones: conflicto)", () -> stands.eliminar("S-06"));
        probar("DELETE reservacion 4 (libera el stand)", () -> reservaciones.eliminar(4));
        probar("DELETE reservacion 4 otra vez (no existe)", () -> reservaciones.eliminar(4));
        probar("DELETE stand S-06", () -> stands.eliminar("S-06"));
        probar("DELETE editorial E-004", () -> editoriales.eliminar("E-004"));
        vista.mostrarMensaje("");
    }

    private void demostrarPagos() {
        LocalDate hoy = LocalDate.now();
        vista.mostrarTitulo("PAGOS (ABONOS A RESERVACIONES)");
        // Reservacion 1: stand S-01 de E-001, costo 4500, limite hoy+2, aun sin pagos

        // ---- CREATE ----
        probar("CREATE pago 4: reservacion 1, abono de 1000", () -> pagos.crear(4, 1, hoy, 1000.0));
        probar("CREATE pago 4 otra vez (id duplicado)", () -> pagos.crear(4, 1, hoy, 500.0));
        probar("CREATE pago con monto negativo", () -> pagos.crear(5, 1, hoy, -50.0));
        probar("CREATE pago a una reservacion que no existe (99)", () -> pagos.crear(5, 99, hoy, 500.0));
        probar("CREATE pago que excede el saldo pendiente", () -> pagos.crear(5, 1, hoy, 99999.0));
        probar("CREATE pago posterior a la fecha limite", () -> pagos.crear(5, 1, hoy.plusDays(30), 100.0));
        probar("CREATE pago 5: reservacion 1, abono de 1500 (llega al 55%: S-01 pasa a OCUPADO)", () ->
                pagos.crear(5, 1, hoy, 1500.0));
        vista.mostrarResumenPagos(1, 4500.0, pagos.totalPagado(1));

        // ---- UPDATE ----
        probar("UPDATE pago 4: monto de 1000 a 800", () -> pagos.actualizar(4, hoy, 800.0));
        probar("UPDATE pago 99 (no existe)", () -> pagos.actualizar(99, hoy, 800.0));

        // ---- READ: lista por mes y por reservacion de una editorial ----
        try {
            vista.mostrarPagos("PAGOS REALIZADOS EN " + hoy.getMonthValue() + "/" + hoy.getYear(),
                    pagos.listarPorMes(hoy.getYear(), hoy.getMonthValue()));
            vista.mostrarPagos("PAGOS DE LA RESERVACION 1 DE LA EDITORIAL E-001",
                    pagos.listarPorReservacion("E-001", 1));
        } catch (FileyException e) {
            vista.mostrarErrorLogico(e);
        }
        probar("READ pagos de la reservacion 1 pidiendo la editorial E-002 (no le pertenece)", () ->
                pagos.listarPorReservacion("E-002", 1));
        probar("READ pagos del mes 13 (mes invalido)", () -> pagos.listarPorMes(hoy.getYear(), 13));

        // ---- DELETE ----
        probar("DELETE reservacion 1 (tiene pagos: conflicto)", () -> reservaciones.eliminar(1));
        probar("DELETE pago 5 (S-01 vuelve a RESERVADO al bajar del 50%)", () -> pagos.eliminar(5));
        probar("DELETE pago 4", () -> pagos.eliminar(4));
        probar("DELETE pago 4 otra vez (no existe)", () -> pagos.eliminar(4));
        vista.mostrarMensaje("");
    }

    /** Ejecuta una operacion: si funciona dice OK; si falla, la Vista muestra el motivo. */
    private void probar(String titulo, Operacion operacion) {
        vista.mostrarMensaje("-> " + titulo);
        try {
            operacion.ejecutar();
            vista.mostrarMensaje("   [OK]");
        } catch (FileyException e) {
            vista.mostrarErrorLogico(e);
        } catch (DataAccessException e) {
            vista.mostrarError("Error de base de datos", e);
        }
    }
}
