package ec.edu.udla.soctriage.excepciones;

/** Se lanza al intentar atender o consultar un incidente cuando la cola está vacía. */
public class ColaVaciaException extends RuntimeException {

    public ColaVaciaException() {
        super("No hay incidentes en la cola de prioridad.");
    }
}
