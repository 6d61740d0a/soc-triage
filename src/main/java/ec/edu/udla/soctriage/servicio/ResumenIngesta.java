package ec.edu.udla.soctriage.servicio;

import ec.edu.udla.soctriage.modelo.Incidente;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Contadores y resultados de procesar un lote de alertas en el módulo de ingesta. */
public class ResumenIngesta {

    int recibidas;
    int duplicadas;
    int idRepetido;
    int enListaBlanca;
    int bajaConfianza;
    int correlacionadas;
    final List<Incidente> creados = new ArrayList<>();
    final Set<Incidente> actualizados = new LinkedHashSet<>();
    final List<String> bitacora = new ArrayList<>();

    public int getRecibidas() { return recibidas; }
    public int getDuplicadas() { return duplicadas; }
    public int getIdRepetido() { return idRepetido; }
    public int getEnListaBlanca() { return enListaBlanca; }
    public int getBajaConfianza() { return bajaConfianza; }
    public int getCorrelacionadas() { return correlacionadas; }
    public List<Incidente> getCreados() { return Collections.unmodifiableList(creados); }
    public Set<Incidente> getActualizados() { return Collections.unmodifiableSet(actualizados); }
    public List<String> getBitacora() { return Collections.unmodifiableList(bitacora); }

    /** Porcentaje de reducción de ruido: alertas recibidas frente a incidentes nuevos. */
    public double getReduccionRuido() {
        if (recibidas == 0) return 0;
        return 100.0 * (recibidas - creados.size()) / recibidas;
    }
}
