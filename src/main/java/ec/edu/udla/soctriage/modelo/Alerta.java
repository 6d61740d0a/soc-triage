package ec.edu.udla.soctriage.modelo;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Alerta individual generada por una herramienta de detección (IDS, EDR, firewall…).
 * Es inmutable: una vez validada no cambia.
 */
public class Alerta {

    private final String id;
    private final LocalDateTime fechaHora;
    private final String fuente;
    private final String firma;
    private final String ipOrigen;
    private final String ipDestino;
    private final double cvss;
    private final double confianza;
    private final Categoria categoria;
    private final List<Indicador> indicadores;

    public Alerta(String id, LocalDateTime fechaHora, String fuente, String firma,
                  String ipOrigen, String ipDestino, double cvss, double confianza,
                  Categoria categoria, List<Indicador> indicadores) {
        this.id = id;
        this.fechaHora = fechaHora;
        this.fuente = fuente;
        this.firma = firma;
        this.ipOrigen = ipOrigen;
        this.ipDestino = ipDestino;
        this.cvss = cvss;
        this.confianza = confianza;
        this.categoria = categoria;
        this.indicadores = new ArrayList<>(indicadores);
    }

    /**
     * Huella para deduplicar: dos alertas con la misma firma, IP de origen e IP de destino
     * representan el mismo evento visto por varios sensores.
     */
    public String getHuella() {
        return firma.toLowerCase() + "|" + ipOrigen + "|" + ipDestino;
    }

    /** Clave de correlación: misma IP de origen y misma categoría. */
    public String getClaveCorrelacion() {
        return ipOrigen + "|" + categoria.name();
    }

    public String getId() { return id; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public String getFuente() { return fuente; }
    public String getFirma() { return firma; }
    public String getIpOrigen() { return ipOrigen; }
    public String getIpDestino() { return ipDestino; }
    public double getCvss() { return cvss; }
    public double getConfianza() { return confianza; }
    public Categoria getCategoria() { return categoria; }
    public List<Indicador> getIndicadores() { return Collections.unmodifiableList(indicadores); }

    @Override
    public String toString() {
        return id + " [" + categoria + "] " + ipOrigen + " → " + ipDestino;
    }
}
