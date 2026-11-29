package ec.edu.udla.soctriage.servicio;

import ec.edu.udla.soctriage.estructuras.Ordenamiento;
import ec.edu.udla.soctriage.modelo.Alerta;
import ec.edu.udla.soctriage.modelo.EstadoIncidente;
import ec.edu.udla.soctriage.modelo.Incidente;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Módulo 1: ingesta, deduplicación y correlación de alertas.
 *
 * <p>Proceso por lote:</p>
 * <ol>
 *   <li>Ordenar las alertas por fecha y hora (Merge Sort, O(n log n)).</li>
 *   <li>Para cada alerta (O(1) promedio por alerta gracias a las tablas hash):
 *     <ul>
 *       <li>descartar si su id ya fue procesado;</li>
 *       <li>descartar si está en la lista blanca;</li>
 *       <li>deduplicar: misma huella (firma + IP origen + IP destino) dentro de 5 minutos;</li>
 *       <li>registrar sin incidente si la confianza es &lt; 0,2 y el activo tiene criticidad 1;</li>
 *       <li>correlacionar: misma IP de origen y categoría dentro de 15 minutos: mismo incidente;</li>
 *       <li>si no hay correlación, crear un incidente nuevo.</li>
 *     </ul>
 *   </li>
 * </ol>
 * <p>Total del lote: O(n log n) por el ordenamiento; el resto es O(n).</p>
 */
public class MotorCorrelacion {

    public static final int VENTANA_DEDUPLICACION_MIN = 5;
    public static final int VENTANA_CORRELACION_MIN = 15;
    public static final double CONFIANZA_MINIMA = 0.2;

    private final InventarioActivos inventario;
    private final ListaBlanca listaBlanca;
    private final List<ObservadorIncidentes> observadores = new ArrayList<>();

    /** ids de alertas ya procesadas (evita procesar dos veces el mismo archivo). */
    private final Set<String> idsProcesados = new HashSet<>();
    /** huella -> fecha de la alerta original, para la ventana de deduplicación. */
    private final Map<String, LocalDateTime> huellaVista = new HashMap<>();
    /** huella -> incidente al que pertenece, para contar los duplicados absorbidos. */
    private final Map<String, Incidente> incidentePorHuella = new HashMap<>();
    /** clave de correlación (IP origen + categoría) -> último incidente abierto con esa clave. */
    private final Map<String, Incidente> incidentesAbiertos = new HashMap<>();
    /** todos los incidentes generados, en orden de creación. */
    private final List<Incidente> historico = new ArrayList<>();

    private int contadorIncidentes = 0;

    public MotorCorrelacion(InventarioActivos inventario, ListaBlanca listaBlanca) {
        this.inventario = inventario;
        this.listaBlanca = listaBlanca;
    }

    public void agregarObservador(ObservadorIncidentes o) {
        observadores.add(o);
    }

    public ResumenIngesta procesar(List<Alerta> lote) {
        ResumenIngesta r = new ResumenIngesta();
        List<Alerta> ordenadas = Ordenamiento.mergeSort(lote, Comparator.comparing(Alerta::getFechaHora));

        for (Alerta a : ordenadas) {
            r.recibidas++;

            if (!idsProcesados.add(a.getId())) {
                r.idRepetido++;
                r.bitacora.add(a.getId() + ": id ya procesado anteriormente, se ignora");
                continue;
            }
            if (listaBlanca.contiene(a)) {
                r.enListaBlanca++;
                r.bitacora.add(a.getId() + ": origen o firma en lista blanca, se descarta");
                continue;
            }

            LocalDateTime original = huellaVista.get(a.getHuella());
            if (original != null && minutosEntre(original, a.getFechaHora()) <= VENTANA_DEDUPLICACION_MIN) {
                r.duplicadas++;
                Incidente inc = incidentePorHuella.get(a.getHuella());
                if (inc != null) inc.registrarDuplicado();
                r.bitacora.add(a.getId() + ": duplicada (misma firma y origen/destino en ≤ "
                        + VENTANA_DEDUPLICACION_MIN + " min)");
                continue;
            }
            huellaVista.put(a.getHuella(), a.getFechaHora());

            int criticidad = inventario.criticidadDe(a.getIpDestino());
            if (a.getConfianza() < CONFIANZA_MINIMA && criticidad == 1) {
                r.bajaConfianza++;
                r.bitacora.add(a.getId() + ": confianza baja sobre activo de criticidad 1, se registra sin incidente");
                continue;
            }

            Incidente abierto = incidentesAbiertos.get(a.getClaveCorrelacion());
            if (abierto != null
                    && abierto.getEstado() == EstadoIncidente.EN_COLA
                    && minutosEntre(abierto.getUltimaAlerta(), a.getFechaHora()) <= VENTANA_CORRELACION_MIN) {
                abierto.agregarAlerta(a, criticidad);
                incidentePorHuella.put(a.getHuella(), abierto);
                r.correlacionadas++;
                r.actualizados.add(abierto);
                r.bitacora.add(a.getId() + ": correlacionada con " + abierto.getId());
                observadores.forEach(o -> o.incidenteActualizado(abierto));
            } else {
                Incidente nuevo = new Incidente(generarId(), a, criticidad);
                incidentesAbiertos.put(a.getClaveCorrelacion(), nuevo);
                incidentePorHuella.put(a.getHuella(), nuevo);
                historico.add(nuevo);
                r.creados.add(nuevo);
                r.bitacora.add(a.getId() + ": crea " + nuevo.getId());
                observadores.forEach(o -> o.incidenteCreado(nuevo));
            }
        }
        r.actualizados.removeAll(r.creados);   // solo los que ya existían antes del lote
        observadores.forEach(ObservadorIncidentes::loteProcesado);
        return r;
    }

    private static long minutosEntre(LocalDateTime desde, LocalDateTime hasta) {
        return Math.abs(Duration.between(desde, hasta).toMinutes());
    }

    private String generarId() {
        contadorIncidentes++;
        return String.format("INC-%04d", contadorIncidentes);
    }

    public List<Incidente> getHistorico() {
        return new ArrayList<>(historico);
    }

    public void reiniciar() {
        idsProcesados.clear();
        huellaVista.clear();
        incidentePorHuella.clear();
        incidentesAbiertos.clear();
        historico.clear();
        contadorIncidentes = 0;
    }
}
