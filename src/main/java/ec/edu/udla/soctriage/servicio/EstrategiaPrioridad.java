package ec.edu.udla.soctriage.servicio;

import ec.edu.udla.soctriage.modelo.Incidente;

import java.time.LocalDateTime;

/**
 * Patrón Estrategia: permite cambiar la fórmula de prioridad sin modificar el gestor de la cola.
 */
public interface EstrategiaPrioridad {

    /** Devuelve una prioridad entre 0 y 100. */
    double calcular(Incidente incidente, LocalDateTime ahora);

    /** Descripción legible de la fórmula, para mostrarla en la interfaz. */
    String descripcion();
}
