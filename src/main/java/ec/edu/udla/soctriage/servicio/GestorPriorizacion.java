package ec.edu.udla.soctriage.servicio;

import ec.edu.udla.soctriage.estructuras.MonticuloIndexado;
import ec.edu.udla.soctriage.excepciones.ColaVaciaException;
import ec.edu.udla.soctriage.modelo.EstadoIncidente;
import ec.edu.udla.soctriage.modelo.Incidente;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * MÓDULO 2 — Priorización (triaje) de incidentes.
 *
 * <p>Mantiene la cola de atención en un {@link MonticuloIndexado}: el incidente más urgente
 * siempre está en la raíz. Recibe los incidentes del motor de correlación como observador.</p>
 *
 * <p>Usa un reloj simulado para poder demostrar el envejecimiento y el vencimiento de SLA
 * sin esperar tiempo real.</p>
 */
public class GestorPriorizacion implements ObservadorIncidentes {

    /**
     * Orden de urgencia: mayor prioridad primero; ante empate, el incidente más antiguo
     * (regla de negocio); ante empate total, el id menor para que el orden sea determinista.
     */
    public static final Comparator<Incidente> POR_URGENCIA =
            Comparator.comparingDouble(Incidente::getPrioridad)
                    .thenComparing(Incidente::getFechaCreacion, Comparator.reverseOrder())
                    .thenComparing(Incidente::getId, Comparator.reverseOrder());

    private final MonticuloIndexado<String, Incidente> cola =
            new MonticuloIndexado<>(POR_URGENCIA, Incidente::getId);
    private final List<Incidente> atendidos = new ArrayList<>();
    private final EstrategiaPrioridad estrategia;
    private LocalDateTime reloj;

    public GestorPriorizacion(EstrategiaPrioridad estrategia) {
        this.estrategia = estrategia;
    }

    // ----------------------------------------------------------- llegada de incidentes

    @Override
    public void incidenteCreado(Incidente inc) {
        sincronizarReloj(inc.getUltimaAlerta());
        inc.setPrioridad(estrategia.calcular(inc, reloj));
        cola.insertar(inc);                                    // O(log n)
    }

    @Override
    public void incidenteActualizado(Incidente inc) {
        sincronizarReloj(inc.getUltimaAlerta());
        if (cola.contiene(inc.getId())) {                      // O(1)
            inc.setPrioridad(estrategia.calcular(inc, reloj));
            cola.actualizar(inc.getId());                      // increase-key O(log n)
        }
    }

    /**
     * Al terminar un lote, el reloj quedó en la hora de la última alerta: se recalculan todas
     * las prioridades con esa misma hora para que el envejecimiento sea consistente. O(n).
     */
    @Override
    public void loteProcesado() {
        if (reloj != null && !cola.estaVacio()) {
            recalcularTodo();
        }
    }

    private void recalcularTodo() {
        for (Incidente inc : cola.elementos()) {
            inc.setPrioridad(estrategia.calcular(inc, reloj));
        }
        cola.reconstruir();                                    // Floyd O(n)
    }

    private void sincronizarReloj(LocalDateTime t) {
        if (reloj == null || t.isAfter(reloj)) {
            reloj = t;
        }
    }

    // ----------------------------------------------------------- operaciones del módulo

    /** Consulta el incidente más urgente sin retirarlo. O(1). */
    public Incidente verSiguiente() {
        return cola.verMaximo();
    }

    /** Retira el incidente más urgente y lo pasa a "En atención". O(log n). */
    public Incidente atenderSiguiente() {
        if (cola.estaVacio()) {
            throw new ColaVaciaException();
        }
        Incidente inc = cola.extraerMaximo();
        inc.setEstado(EstadoIncidente.EN_ATENCION);
        atendidos.add(inc);
        return inc;
    }

    /**
     * Avanza el reloj simulado y aplica envejecimiento a toda la cola:
     * recalcula n prioridades O(n) y reconstruye el montículo con Floyd O(n).
     */
    public void avanzarReloj(int minutos) {
        if (minutos <= 0) {
            throw new IllegalArgumentException("Los minutos deben ser mayores que cero.");
        }
        if (reloj == null) {
            throw new IllegalStateException("Todavía no hay incidentes: cargue alertas primero.");
        }
        reloj = reloj.plusMinutes(minutos);
        recalcularTodo();
    }

    /** Busca un incidente en cola por su id. O(1) promedio gracias al índice del montículo. */
    public Incidente buscarPorId(String id) {
        return cola.obtener(id == null ? "" : id.trim().toUpperCase());
    }

    /** Lista de la cola del más al menos urgente. O(n log n). */
    public List<Incidente> colaOrdenada() {
        return cola.enOrden();
    }

    /** Cantidad de incidentes en cola con el SLA de primera respuesta vencido. O(n). */
    public int slaVencidos() {
        int c = 0;
        for (Incidente inc : cola.elementos()) {
            if (inc.slaRestante(reloj) < 0) c++;
        }
        return c;
    }

    public List<Incidente> getAtendidos() {
        return Collections.unmodifiableList(atendidos);
    }

    public int tamanioCola() {
        return cola.tamanio();
    }

    public LocalDateTime getReloj() {
        return reloj;
    }

    public EstrategiaPrioridad getEstrategia() {
        return estrategia;
    }

    public boolean invariantesCorrectas() {
        return cola.verificarInvariantes();
    }

    public void reiniciar() {
        while (!cola.estaVacio()) cola.extraerMaximo();
        atendidos.clear();
        reloj = null;
    }
}
