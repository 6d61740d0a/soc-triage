package ec.edu.udla.soctriage.estructuras;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Algoritmos de ordenamiento propios.
 *
 * <p>Merge Sort se usa para ordenar cronológicamente las alertas antes de deduplicarlas y
 * correlacionarlas: las ventanas de tiempo (5 y 15 minutos) solo funcionan si las alertas
 * se procesan en orden. Se eligió Merge Sort porque es <b>estable</b> (dos alertas con la misma
 * hora conservan el orden del archivo) y garantiza O(n log n) incluso en el peor caso.</p>
 */
public final class Ordenamiento {

    private Ordenamiento() {
    }

    /** Ordena la lista con Merge Sort. Tiempo O(n log n), espacio adicional O(n). */
    public static <T> List<T> mergeSort(List<T> lista, Comparator<T> comparador) {
        if (lista.size() <= 1) {
            return new ArrayList<>(lista);
        }
        int medio = lista.size() / 2;
        List<T> izquierda = mergeSort(lista.subList(0, medio), comparador);
        List<T> derecha = mergeSort(lista.subList(medio, lista.size()), comparador);
        return mezclar(izquierda, derecha, comparador);
    }

    private static <T> List<T> mezclar(List<T> izq, List<T> der, Comparator<T> comparador) {
        List<T> resultado = new ArrayList<>(izq.size() + der.size());
        int i = 0;
        int j = 0;
        while (i < izq.size() && j < der.size()) {
            // "<=" mantiene la estabilidad: ante empate gana el elemento de la izquierda
            if (comparador.compare(izq.get(i), der.get(j)) <= 0) {
                resultado.add(izq.get(i++));
            } else {
                resultado.add(der.get(j++));
            }
        }
        while (i < izq.size()) resultado.add(izq.get(i++));
        while (j < der.size()) resultado.add(der.get(j++));
        return resultado;
    }
}
