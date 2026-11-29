package ec.edu.udla.soctriage.modelo;

/**
 * Severidad derivada de la prioridad calculada (regla de negocio del Progreso 1).
 * Cada nivel tiene un umbral mínimo de prioridad y un SLA de primera respuesta.
 */
public enum Severidad {
    CRITICA("CRÍTICA", 80, 15),
    ALTA("ALTA", 60, 60),
    MEDIA("MEDIA", 40, 240),
    BAJA("BAJA", 0, 1440);

    private final String etiqueta;
    private final double umbralMinimo;
    private final int slaMinutos;

    Severidad(String etiqueta, double umbralMinimo, int slaMinutos) {
        this.etiqueta = etiqueta;
        this.umbralMinimo = umbralMinimo;
        this.slaMinutos = slaMinutos;
    }

    /** Clasifica una prioridad (0–100): ≥80 CRÍTICA, 60–79 ALTA, 40–59 MEDIA, &lt;40 BAJA. */
    public static Severidad desdePrioridad(double prioridad) {
        for (Severidad s : values()) {   // los valores están de mayor a menor umbral
            if (prioridad >= s.umbralMinimo) {
                return s;
            }
        }
        return BAJA;
    }

    public int getSlaMinutos() {
        return slaMinutos;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
