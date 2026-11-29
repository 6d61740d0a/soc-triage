package ec.edu.udla.soctriage.modelo;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Incidente: agrupa una o más alertas correlacionadas (misma IP de origen y categoría
 * dentro de la ventana de correlación). Es el elemento que se prioriza.
 */
public class Incidente {

    private final String id;
    private final Categoria categoria;
    private final String ipOrigen;
    private final LocalDateTime fechaCreacion;
    private final List<Alerta> alertas = new ArrayList<>();

    private LocalDateTime ultimaAlerta;
    private double cvssMaximo;
    private double confianzaMaxima;
    private int criticidadActivo;     // máxima criticidad entre los activos afectados
    private int duplicadosAbsorbidos; // alertas repetidas que no generaron incidente nuevo

    private double prioridad;
    private Severidad severidad = Severidad.BAJA;
    private EstadoIncidente estado = EstadoIncidente.EN_COLA;

    public Incidente(String id, Alerta primeraAlerta, int criticidadActivo) {
        this.id = id;
        this.categoria = primeraAlerta.getCategoria();
        this.ipOrigen = primeraAlerta.getIpOrigen();
        this.fechaCreacion = primeraAlerta.getFechaHora();
        this.criticidadActivo = criticidadActivo;
        agregarAlerta(primeraAlerta, criticidadActivo);
    }

    /** Incorpora una alerta correlacionada y actualiza los valores máximos. */
    public final void agregarAlerta(Alerta alerta, int criticidad) {
        alertas.add(alerta);
        ultimaAlerta = alerta.getFechaHora();
        cvssMaximo = Math.max(cvssMaximo, alerta.getCvss());
        confianzaMaxima = Math.max(confianzaMaxima, alerta.getConfianza());
        criticidadActivo = Math.max(criticidadActivo, criticidad);
    }

    public void registrarDuplicado() {
        duplicadosAbsorbidos++;
    }

    /** Minutos que el incidente lleva en cola respecto al reloj del sistema. */
    public long minutosEnCola(LocalDateTime ahora) {
        long minutos = java.time.Duration.between(fechaCreacion, ahora).toMinutes();
        return Math.max(0, minutos);
    }

    /** Minutos restantes del SLA (negativo si ya está vencido). */
    public long slaRestante(LocalDateTime ahora) {
        return severidad.getSlaMinutos() - minutosEnCola(ahora);
    }

    public void setPrioridad(double prioridad) {
        this.prioridad = prioridad;
        this.severidad = Severidad.desdePrioridad(prioridad);
    }

    public void setEstado(EstadoIncidente estado) {
        this.estado = estado;
    }

    public String getId() { return id; }
    public Categoria getCategoria() { return categoria; }
    public String getIpOrigen() { return ipOrigen; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public LocalDateTime getUltimaAlerta() { return ultimaAlerta; }
    public List<Alerta> getAlertas() { return Collections.unmodifiableList(alertas); }
    public int getNumeroAlertas() { return alertas.size(); }
    public double getCvssMaximo() { return cvssMaximo; }
    public double getConfianzaMaxima() { return confianzaMaxima; }
    public int getCriticidadActivo() { return criticidadActivo; }
    public int getDuplicadosAbsorbidos() { return duplicadosAbsorbidos; }
    public double getPrioridad() { return prioridad; }
    public Severidad getSeveridad() { return severidad; }
    public EstadoIncidente getEstado() { return estado; }

    @Override
    public String toString() {
        return String.format("%s %s desde %s (P=%.1f, %s)", id, categoria, ipOrigen, prioridad, severidad);
    }
}
