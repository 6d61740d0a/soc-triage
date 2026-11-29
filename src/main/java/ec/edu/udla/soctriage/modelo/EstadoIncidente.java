package ec.edu.udla.soctriage.modelo;

/** Estados del ciclo de vida implementados en el Progreso 2. */
public enum EstadoIncidente {
    EN_COLA("En cola"),
    EN_ATENCION("En atención");

    private final String etiqueta;

    EstadoIncidente(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
