package mx.filey.modelo;

/** Resultado de consulta; no se almacena en una tabla adicional. */
public record ResumenPagoEditorial(String idEditorial, String nombre,
                                  double costoTotal, double totalPagado, double saldoPendiente) { }
