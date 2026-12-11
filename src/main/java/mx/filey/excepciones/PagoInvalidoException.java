package mx.filey.excepciones;

/** Regla de pagos violada: monto mayor al saldo pendiente o pago fuera de la fecha limite. */
public class PagoInvalidoException extends FileyException {
    public PagoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
