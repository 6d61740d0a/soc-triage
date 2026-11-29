package ec.edu.udla.soctriage.modelo;

/**
 * Categorías de amenaza que maneja el SOC.
 * Se usan como parte de la clave de correlación (IP de origen + categoría).
 */
public enum Categoria {
    MALWARE("Malware"),
    FUERZA_BRUTA("Fuerza bruta"),
    PHISHING("Phishing"),
    ESCANEO("Escaneo de puertos"),
    EXFILTRACION("Exfiltración de datos"),
    DENEGACION_SERVICIO("Denegación de servicio"),
    OTRO("Otro");

    private final String etiqueta;

    Categoria(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    /**
     * Convierte un texto del CSV en una categoría.
     * @throws IllegalArgumentException si el texto no corresponde a ninguna categoría.
     */
    public static Categoria desdeTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("la categoría está vacía");
        }
        String normalizado = texto.trim().toUpperCase().replace(' ', '_');
        for (Categoria c : values()) {
            if (c.name().equals(normalizado)) {
                return c;
            }
        }
        throw new IllegalArgumentException("categoría desconocida: '" + texto.trim() + "'");
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
