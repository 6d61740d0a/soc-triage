package ec.edu.udla.soctriage.excepciones;

/**
 * Se lanza cuando una alerta (desde CSV o desde el formulario) no cumple las validaciones.
 * Guarda el número de línea para que la interfaz pueda informar dónde está el error.
 */
public class DatosInvalidosException extends Exception {

    private final int linea;

    public DatosInvalidosException(String mensaje) {
        this(mensaje, -1);
    }

    public DatosInvalidosException(String mensaje, int linea) {
        super(mensaje);
        this.linea = linea;
    }

    /** Línea del archivo donde ocurrió el error, o -1 si vino del formulario. */
    public int getLinea() {
        return linea;
    }
}
