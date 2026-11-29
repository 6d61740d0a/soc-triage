package ec.edu.udla.soctriage.servicio;

import ec.edu.udla.soctriage.modelo.Alerta;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * Disparadores benignos conocidos (IPs de escáneres internos, firmas ruidosas aprobadas).
 * HashSet: la consulta "¿está en la lista?" cuesta O(1) promedio por alerta.
 */
public class ListaBlanca {

    private final Set<String> valores = new HashSet<>();

    public void agregar(String valor) {
        if (valor != null && !valor.isBlank()) {
            valores.add(valor.trim().toLowerCase());
        }
    }

    public void agregarTodos(Collection<String> lista) {
        lista.forEach(this::agregar);
    }

    /** Una alerta es benigna si su IP de origen o su firma están en la lista. */
    public boolean contiene(Alerta alerta) {
        return valores.contains(alerta.getIpOrigen().toLowerCase())
                || valores.contains(alerta.getFirma().toLowerCase());
    }

    public int tamanio() {
        return valores.size();
    }
}
