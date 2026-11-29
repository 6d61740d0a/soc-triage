package ec.edu.udla.soctriage.modelo;

/**
 * Activo protegido por el SOC. En el Progreso 2 solo se usa como dato de apoyo:
 * su criticidad (1–4) entra en la fórmula de prioridad.
 */
public class Activo {

    private final String ip;
    private final String hostname;
    private final int criticidad;

    public Activo(String ip, String hostname, int criticidad) {
        if (criticidad < 1 || criticidad > 4) {
            throw new IllegalArgumentException("la criticidad debe estar entre 1 y 4");
        }
        this.ip = ip;
        this.hostname = hostname;
        this.criticidad = criticidad;
    }

    public String getIp() {
        return ip;
    }

    public String getHostname() {
        return hostname;
    }

    public int getCriticidad() {
        return criticidad;
    }
}
