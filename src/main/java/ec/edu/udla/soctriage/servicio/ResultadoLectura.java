package ec.edu.udla.soctriage.servicio;

import ec.edu.udla.soctriage.excepciones.DatosInvalidosException;
import ec.edu.udla.soctriage.modelo.Alerta;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Resultado de leer un archivo de alertas: las válidas y los errores encontrados por línea. */
public class ResultadoLectura {

    private final List<Alerta> alertasValidas = new ArrayList<>();
    private final List<DatosInvalidosException> errores = new ArrayList<>();
    private int lineasLeidas;

    void agregarValida(Alerta a) {
        alertasValidas.add(a);
    }

    void agregarError(DatosInvalidosException e) {
        errores.add(e);
    }

    void contarLinea() {
        lineasLeidas++;
    }

    public List<Alerta> getAlertasValidas() {
        return Collections.unmodifiableList(alertasValidas);
    }

    public List<DatosInvalidosException> getErrores() {
        return Collections.unmodifiableList(errores);
    }

    public int getLineasLeidas() {
        return lineasLeidas;
    }
}
