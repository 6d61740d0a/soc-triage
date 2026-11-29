package ec.edu.udla.soctriage.modelo;

/**
 * Indicador de compromiso (IOC). Clase abstracta: cada tipo concreto
 * define su propia regla de validación (polimorfismo).
 */
public abstract class Indicador {

    protected final String valor;

    protected Indicador(String valor) {
        this.valor = valor == null ? "" : valor.trim();
    }

    /** Nombre del tipo de indicador (IP, HASH, DOMINIO). */
    public abstract String getTipo();

    /** Cada subclase valida el formato de su valor. */
    public abstract boolean esValido();

    public String getValor() {
        return valor;
    }

    @Override
    public String toString() {
        return getTipo() + ":" + valor;
    }
}
