package mx.filey.vista;

import java.util.List;
import mx.filey.excepciones.FileyException;
import mx.filey.modelo.Editorial;
import mx.filey.modelo.Pago;
import mx.filey.modelo.Reservacion;
import mx.filey.modelo.ResumenPagoEditorial;
import mx.filey.modelo.Stand;
import org.springframework.stereotype.Component;

/**
 * VISTA de consola: unica clase que imprime. No consulta la BD ni decide reglas.
 * Practicamente igual a la original; solo cambia que los ids de stand/editorial/reservacion
 * se obtienen navegando los objetos relacionados.
 */
@Component
public class ConsolaVista {

    public void mostrarTitulo(String titulo) {
        System.out.println("=== " + titulo + " ===");
    }

    public void mostrarMensaje(String mensaje) {
        System.out.println(mensaje);
    }

    /** Errores tecnicos (de la BD, etc.). */
    public void mostrarError(String mensaje, Exception e) {
        System.err.println("[ERROR] " + mensaje + ": " + e.getMessage());
    }

    /** Errores logicos / de validacion (paquete excepciones). */
    public void mostrarErrorLogico(FileyException e) {
        System.out.println("   [RECHAZADO] " + e.getMessage());
    }

    public void mostrarStands(List<Stand> stands) {
        System.out.println("--- STANDS (" + stands.size() + ") ---");
        System.out.printf("%-6s %-12s %8s %12s  %s%n", "ID", "DIMENSIONES", "M2", "PRECIO", "ESTADO");
        for (Stand s : stands) {
            System.out.printf("%-6s %-12s %8.1f %12.2f  %s%n", s.getIdStand(), s.getDimensiones(),
                    s.getMetrosCuadrados(), s.getPrecio(), s.getEstado());
        }
        System.out.println();
    }

    public void mostrarEditoriales(List<Editorial> editoriales) {
        System.out.println("--- EDITORIALES (" + editoriales.size() + ") ---");
        System.out.printf("%-7s %-22s %s%n", "ID", "NOMBRE", "CORREO");
        for (Editorial e : editoriales) {
            System.out.printf("%-7s %-22s %s%n", e.getIdEditorial(), e.getNombre(), e.getCorreoContacto());
        }
        System.out.println();
    }

    public void mostrarReservaciones(List<Reservacion> reservaciones) {
        System.out.println("--- RESERVACIONES (" + reservaciones.size() + ") ---");
        System.out.printf("%-4s %-6s %-20s %-12s %-12s %10s  %s%n",
                "ID", "STAND", "EDITORIAL", "FECHA", "VIGENCIA", "COSTO", "LIMITE PAGO");
        for (Reservacion r : reservaciones) {
            String vigencia = r.getVigenciaReserva() == null ? "-" : r.getVigenciaReserva().toString();
            // r.getEditorial().getNombre(): antes requeria otra consulta; ahora viene en el objeto
            System.out.printf("%-4d %-6s %-20s %-12s %-12s %10.2f  %s%n", r.getIdReservacion(),
                    r.getStand().getIdStand(), r.getEditorial().getNombre(), r.getFechaReservacion(),
                    vigencia, r.getCostoTotal(), r.getFechaLimitePago());
        }
        System.out.println();
    }

    public void mostrarPagos(String titulo, List<Pago> pagos) {
        System.out.println("--- " + titulo + " (" + pagos.size() + ") ---");
        System.out.printf("%-6s %-12s %-12s %10s%n", "ID", "RESERVACION", "FECHA", "MONTO");
        double suma = 0;
        for (Pago p : pagos) {
            System.out.printf("%-6d %-12d %-12s %10.2f%n", p.getIdPago(),
                    p.getReservacion().getIdReservacion(), p.getFechaPago(), p.getMonto());
            suma += p.getMonto();
        }
        System.out.printf("%-32s %10.2f%n", "TOTAL", suma);
        System.out.println();
    }

    /** Resumen de cuanto lleva pagado una reservacion. */
    public void mostrarResumenPagos(int idReservacion, double costoTotal, double pagado) {
        System.out.printf("Reservacion %d -> costo total: %.2f | pagado: %.2f (%.0f%%) | saldo: %.2f%n%n",
                idReservacion, costoTotal, pagado, costoTotal == 0 ? 0 : pagado / costoTotal * 100,
                costoTotal - pagado);
    }

    public void mostrarResumenEditoriales(String titulo, List<ResumenPagoEditorial> editoriales) {
        System.out.println("--- " + titulo + " (" + editoriales.size() + ") ---");
        System.out.printf("%-7s %-24s %12s %12s %12s%n", "ID", "EDITORIAL", "COSTO", "PAGADO", "SALDO");
        double saldoTotal = 0;
        for (ResumenPagoEditorial e : editoriales) {
            System.out.printf("%-7s %-24s %12.2f %12.2f %12.2f%n", e.idEditorial(), e.nombre(),
                    e.costoTotal(), e.totalPagado(), e.saldoPendiente());
            saldoTotal += e.saldoPendiente();
        }
        if (editoriales.isEmpty()) {
            System.out.println("(sin editoriales)");
        }
        System.out.printf("%-59s %12.2f%n%n", "SALDO TOTAL", saldoTotal);
    }

    public void mostrarAvisos(String titulo, List<String> avisos) {
        System.out.println("--- " + titulo + " ---");
        if (avisos.isEmpty()) {
            System.out.println("(sin avisos)");
        }
        for (String aviso : avisos) {
            System.out.println(aviso);
        }
        System.out.println();
    }
}
