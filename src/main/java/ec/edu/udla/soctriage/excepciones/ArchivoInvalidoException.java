package ec.edu.udla.soctriage.excepciones;

/** Se lanza cuando el archivo completo no se puede usar (no existe, está vacío o no tiene el encabezado esperado). */
public class ArchivoInvalidoException extends Exception {

    public ArchivoInvalidoException(String mensaje) {
        super(mensaje);
    }

    public ArchivoInvalidoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
