package ec.edu.udla.soctriage.servicio;

import ec.edu.udla.soctriage.modelo.Activo;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * Inventario de activos indexado por IP (HashMap → búsqueda O(1) promedio).
 * En el Progreso 2 es un componente de apoyo; el módulo completo de inventario queda para la entrega final.
 */
public class InventarioActivos {

    /** Regla de negocio: un destino que no está en el inventario recibe criticidad 2. */
    public static final int CRITICIDAD_POR_DEFECTO = 2;

    private final Map<String, Activo> porIp = new HashMap<>();

    public void agregar(Activo activo) {
        porIp.put(activo.getIp(), activo);
    }

    public void agregarTodos(Collection<Activo> activos) {
        activos.forEach(this::agregar);
    }

    public int criticidadDe(String ip) {
        Activo a = porIp.get(ip);
        return a == null ? CRITICIDAD_POR_DEFECTO : a.getCriticidad();
    }

    public Activo buscar(String ip) {
        return porIp.get(ip);
    }

    public int tamanio() {
        return porIp.size();
    }
}
