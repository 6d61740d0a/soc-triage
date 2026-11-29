package ec.edu.udla.soctriage.estructuras;

import ec.edu.udla.soctriage.excepciones.ColaVaciaException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Montículo binario de máximos indexado (implementación propia — Alternativa B del Progreso 1).
 *
 * <p>Combina dos estructuras:</p>
 * <ul>
 *   <li>Un arreglo dinámico ({@code ArrayList}) que guarda el árbol binario completo:
 *       el hijo izquierdo de i está en 2i+1, el derecho en 2i+2 y el padre en (i-1)/2.</li>
 *   <li>Una tabla hash ({@code HashMap}) clave → posición en el arreglo, para encontrar
 *       cualquier elemento en O(1) y poder actualizar su prioridad sin recorrer el montículo.</li>
 * </ul>
 *
 * <p>Complejidades: insertar O(log n), extraerMaximo O(log n), verMaximo O(1),
 * obtener/contiene O(1) promedio, actualizar O(log n), reconstruir O(n), enOrden O(n log n).</p>
 *
 * @param <K> tipo de la clave única (por ejemplo, el id del incidente)
 * @param <T> tipo del elemento almacenado
 */
public class MonticuloIndexado<K, T> {

    private final List<T> datos = new ArrayList<>();
    private final Map<K, Integer> posiciones = new HashMap<>();
    private final Comparator<T> comparador;      // compara(a, b) > 0  ⇒  a es más urgente que b
    private final Function<T, K> extractorClave;

    public MonticuloIndexado(Comparator<T> comparador, Function<T, K> extractorClave) {
        this.comparador = comparador;
        this.extractorClave = extractorClave;
    }

    /** Inserta un elemento nuevo. O(log n). */
    public void insertar(T elemento) {
        K clave = extractorClave.apply(elemento);
        if (posiciones.containsKey(clave)) {
            throw new IllegalArgumentException("La clave ya existe en el montículo: " + clave);
        }
        datos.add(elemento);
        posiciones.put(clave, datos.size() - 1);
        subir(datos.size() - 1);
    }

    /** Devuelve el elemento más urgente sin retirarlo. O(1). */
    public T verMaximo() {
        if (datos.isEmpty()) {
            throw new ColaVaciaException();
        }
        return datos.get(0);
    }

    /** Retira y devuelve el elemento más urgente. O(log n). */
    public T extraerMaximo() {
        if (datos.isEmpty()) {
            throw new ColaVaciaException();
        }
        T maximo = datos.get(0);
        int ultimo = datos.size() - 1;
        intercambiar(0, ultimo);
        datos.remove(ultimo);
        posiciones.remove(extractorClave.apply(maximo));
        if (!datos.isEmpty()) {
            bajar(0);
        }
        return maximo;
    }

    /** Busca un elemento por su clave usando la tabla hash. O(1) promedio. */
    public T obtener(K clave) {
        Integer pos = posiciones.get(clave);
        return pos == null ? null : datos.get(pos);
    }

    public boolean contiene(K clave) {
        return posiciones.containsKey(clave);
    }

    /**
     * Reubica un elemento cuya prioridad cambió (increase-key / decrease-key).
     * La tabla hash da la posición en O(1); luego se sube o se baja en O(log n).
     */
    public void actualizar(K clave) {
        Integer pos = posiciones.get(clave);
        if (pos == null) {
            throw new IllegalArgumentException("No existe la clave en el montículo: " + clave);
        }
        int nuevaPos = subir(pos);
        if (nuevaPos == pos) {
            bajar(pos);
        }
    }

    /**
     * Reconstruye el montículo completo después de cambiar muchas prioridades a la vez
     * (por ejemplo, al aplicar envejecimiento). Algoritmo de Floyd: O(n).
     */
    public void reconstruir() {
        for (int i = datos.size() / 2 - 1; i >= 0; i--) {
            bajar(i);
        }
    }

    /**
     * Devuelve los elementos del más al menos urgente sin modificar el montículo.
     * Trabaja sobre una copia (heapsort): O(n log n).
     */
    public List<T> enOrden() {
        MonticuloIndexado<K, T> copia = new MonticuloIndexado<>(comparador, extractorClave);
        copia.datos.addAll(datos);
        copia.posiciones.putAll(posiciones);
        List<T> resultado = new ArrayList<>(datos.size());
        while (!copia.estaVacio()) {
            resultado.add(copia.extraerMaximo());
        }
        return resultado;
    }

    /** Recorre todos los elementos en el orden interno del arreglo (no ordenado). */
    public List<T> elementos() {
        return new ArrayList<>(datos);
    }

    public int tamanio() {
        return datos.size();
    }

    public boolean estaVacio() {
        return datos.isEmpty();
    }

    /**
     * Verifica las dos invariantes de la estructura (útil en la verificación funcional):
     * 1) cada padre es al menos tan urgente como sus hijos;
     * 2) la tabla hash apunta a la posición correcta de cada elemento.
     */
    public boolean verificarInvariantes() {
        for (int i = 0; i < datos.size(); i++) {
            int izq = 2 * i + 1;
            int der = 2 * i + 2;
            if (izq < datos.size() && comparador.compare(datos.get(izq), datos.get(i)) > 0) return false;
            if (der < datos.size() && comparador.compare(datos.get(der), datos.get(i)) > 0) return false;
            Integer pos = posiciones.get(extractorClave.apply(datos.get(i)));
            if (pos == null || pos != i) return false;
        }
        return posiciones.size() == datos.size();
    }

    // ------------------------------------------------------------------ operaciones internas

    /** Sube el elemento mientras sea más urgente que su padre. Devuelve la posición final. */
    private int subir(int i) {
        while (i > 0) {
            int padre = (i - 1) / 2;
            if (comparador.compare(datos.get(i), datos.get(padre)) <= 0) {
                break;
            }
            intercambiar(i, padre);
            i = padre;
        }
        return i;
    }

    /** Baja el elemento mientras alguno de sus hijos sea más urgente. */
    private void bajar(int i) {
        int n = datos.size();
        while (true) {
            int izq = 2 * i + 1;
            int der = 2 * i + 2;
            int mayor = i;
            if (izq < n && comparador.compare(datos.get(izq), datos.get(mayor)) > 0) mayor = izq;
            if (der < n && comparador.compare(datos.get(der), datos.get(mayor)) > 0) mayor = der;
            if (mayor == i) {
                return;
            }
            intercambiar(i, mayor);
            i = mayor;
        }
    }

    /** Único punto donde se mueven elementos: mantiene sincronizada la tabla hash. */
    private void intercambiar(int i, int j) {
        T a = datos.get(i);
        T b = datos.get(j);
        datos.set(i, b);
        datos.set(j, a);
        posiciones.put(extractorClave.apply(b), i);
        posiciones.put(extractorClave.apply(a), j);
    }
}
