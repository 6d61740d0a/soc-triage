package ec.edu.udla.soctriage.servicio;

import ec.edu.udla.soctriage.excepciones.ArchivoInvalidoException;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Fachada del sistema: crea y conecta los componentes de los dos módulos.
 * La interfaz gráfica solo habla con esta clase.
 */
public class SocTriage {

    private final InventarioActivos inventario = new InventarioActivos();
    private final ListaBlanca listaBlanca = new ListaBlanca();
    private final LectorCSV lector = new LectorCSV();
    private final ValidadorAlerta validador = new ValidadorAlerta();
    private final MotorCorrelacion motor;
    private final GestorPriorizacion priorizacion;

    public SocTriage() {
        motor = new MotorCorrelacion(inventario, listaBlanca);
        priorizacion = new GestorPriorizacion(new PrioridadPonderada());
        motor.agregarObservador(priorizacion);
    }

    /**
     * Carga activos.csv y lista_blanca.csv de la carpeta de datos.
     * Si faltan, el sistema sigue funcionando con valores por defecto y devuelve las advertencias.
     */
    public List<String> cargarConfiguracion(Path carpetaDatos) {
        List<String> avisos = new ArrayList<>();
        try {
            inventario.agregarTodos(lector.leerActivos(carpetaDatos.resolve("activos.csv")));
        } catch (ArchivoInvalidoException e) {
            avisos.add("Inventario de activos no cargado (" + e.getMessage()
                    + "). Todos los destinos tendrán criticidad " + InventarioActivos.CRITICIDAD_POR_DEFECTO + ".");
        }
        try {
            listaBlanca.agregarTodos(lector.leerListaBlanca(carpetaDatos.resolve("lista_blanca.csv")));
        } catch (ArchivoInvalidoException e) {
            avisos.add("Lista blanca no cargada (" + e.getMessage() + ").");
        }
        return avisos;
    }

    public void reiniciar() {
        motor.reiniciar();
        priorizacion.reiniciar();
    }

    public InventarioActivos getInventario() { return inventario; }
    public ListaBlanca getListaBlanca() { return listaBlanca; }
    public LectorCSV getLector() { return lector; }
    public ValidadorAlerta getValidador() { return validador; }
    public MotorCorrelacion getMotor() { return motor; }
    public GestorPriorizacion getPriorizacion() { return priorizacion; }
}
