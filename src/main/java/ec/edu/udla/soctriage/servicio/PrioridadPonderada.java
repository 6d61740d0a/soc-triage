package ec.edu.udla.soctriage.servicio;

import ec.edu.udla.soctriage.modelo.Incidente;

import java.time.LocalDateTime;

/**
 * Fórmula definida en el Progreso 1:
 * <pre>
 *   P = 100 · (0,5 · CVSS/10 + 0,3 · criticidad/4 + 0,2 · confianza) + E
 *   E = +2 por cada 10 minutos en cola, con un máximo de +20 (envejecimiento)
 *   P se acota a 100
 * </pre>
 */
public class PrioridadPonderada implements EstrategiaPrioridad {

    private final double pesoCvss;
    private final double pesoCriticidad;
    private final double pesoConfianza;

    public PrioridadPonderada() {
        this(0.5, 0.3, 0.2);
    }

    public PrioridadPonderada(double pesoCvss, double pesoCriticidad, double pesoConfianza) {
        double suma = pesoCvss + pesoCriticidad + pesoConfianza;
        if (Math.abs(suma - 1.0) > 1e-9) {
            throw new IllegalArgumentException("Los pesos deben sumar 1 (suman " + suma + ")");
        }
        this.pesoCvss = pesoCvss;
        this.pesoCriticidad = pesoCriticidad;
        this.pesoConfianza = pesoConfianza;
    }

    @Override
    public double calcular(Incidente inc, LocalDateTime ahora) {
        double base = 100 * (pesoCvss * inc.getCvssMaximo() / 10.0
                + pesoCriticidad * inc.getCriticidadActivo() / 4.0
                + pesoConfianza * inc.getConfianzaMaxima());
        double envejecimiento = Math.min(20, 2 * (inc.minutosEnCola(ahora) / 10));
        double p = Math.min(100, base + envejecimiento);
        return Math.round(p * 10) / 10.0;   // un decimal
    }

    @Override
    public String descripcion() {
        return String.format("P = 100·(%.1f·CVSS/10 + %.1f·criticidad/4 + %.1f·confianza) + envejecimiento (máx. +20)",
                pesoCvss, pesoCriticidad, pesoConfianza);
    }
}
