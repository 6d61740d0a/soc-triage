package ec.edu.udla.soctriage.servicio;

import ec.edu.udla.soctriage.modelo.Incidente;

/**
 * Conecta el módulo de ingesta/correlación con el módulo de priorización (patrón Observador):
 * el motor de correlación avisa y el gestor de priorización reacciona.
 */
public interface ObservadorIncidentes {

    void incidenteCreado(Incidente incidente);

    void incidenteActualizado(Incidente incidente);

    /** Se invoca al terminar un lote completo de alertas. */
    default void loteProcesado() {
    }
}
