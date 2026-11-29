package ec.edu.udla.soctriage.servicio;

import ec.edu.udla.soctriage.excepciones.ArchivoInvalidoException;
import ec.edu.udla.soctriage.excepciones.DatosInvalidosException;
import ec.edu.udla.soctriage.modelo.Activo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Lee los archivos CSV que simulan la exportación de un SIEM.
 * Una línea con errores no detiene la carga: se registra el error y se continúa con la siguiente.
 */
public class LectorCSV {

    private static final String ENCABEZADO_ALERTAS = "id,fecha_hora,fuente,firma,ip_origen,ip_destino,cvss,confianza,categoria,iocs";

    private final ValidadorAlerta validador = new ValidadorAlerta();

    public ResultadoLectura leerAlertas(Path archivo) throws ArchivoInvalidoException {
        List<String> lineas = leerLineas(archivo);
        String encabezado = lineas.get(0).trim().replace("﻿", "").toLowerCase();
        if (!encabezado.equals(ENCABEZADO_ALERTAS)) {
            throw new ArchivoInvalidoException("El encabezado no es el esperado.\nSe esperaba: "
                    + ENCABEZADO_ALERTAS + "\nSe encontró: " + lineas.get(0));
        }

        ResultadoLectura resultado = new ResultadoLectura();
        for (int i = 1; i < lineas.size(); i++) {
            String linea = lineas.get(i);
            if (linea.isBlank()) continue;
            resultado.contarLinea();
            int numeroLinea = i + 1;
            String[] c = linea.split(",", -1);
            try {
                if (c.length != ValidadorAlerta.COLUMNAS) {
                    throw new DatosInvalidosException("se esperaban " + ValidadorAlerta.COLUMNAS
                            + " columnas y hay " + c.length, numeroLinea);
                }
                resultado.agregarValida(validador.construir(c[0], c[1], c[2], c[3], c[4], c[5],
                        c[6], c[7], c[8], c[9], numeroLinea));
            } catch (DatosInvalidosException e) {
                resultado.agregarError(e);
            }
        }
        if (resultado.getLineasLeidas() == 0) {
            throw new ArchivoInvalidoException("El archivo solo tiene encabezado: no contiene alertas.");
        }
        return resultado;
    }

    /** Formato: ip,hostname,criticidad. Las líneas inválidas se ignoran. */
    public List<Activo> leerActivos(Path archivo) throws ArchivoInvalidoException {
        List<String> lineas = leerLineas(archivo);
        List<Activo> activos = new ArrayList<>();
        for (int i = 1; i < lineas.size(); i++) {
            String[] c = lineas.get(i).split(",", -1);
            if (c.length < 3) continue;
            try {
                activos.add(new Activo(c[0].trim(), c[1].trim(), Integer.parseInt(c[2].trim())));
            } catch (IllegalArgumentException e) {
                // línea inválida: se omite
            }
        }
        return activos;
    }

    /** Formato: una IP o una firma por línea (después del encabezado "valor"). */
    public List<String> leerListaBlanca(Path archivo) throws ArchivoInvalidoException {
        List<String> lineas = leerLineas(archivo);
        List<String> valores = new ArrayList<>();
        for (int i = 1; i < lineas.size(); i++) {
            if (!lineas.get(i).isBlank()) valores.add(lineas.get(i).trim());
        }
        return valores;
    }

    private List<String> leerLineas(Path archivo) throws ArchivoInvalidoException {
        if (archivo == null || !Files.exists(archivo)) {
            throw new ArchivoInvalidoException("El archivo no existe: " + archivo);
        }
        if (Files.isDirectory(archivo)) {
            throw new ArchivoInvalidoException("La ruta es una carpeta, no un archivo: " + archivo);
        }
        try {
            List<String> lineas = Files.readAllLines(archivo, StandardCharsets.UTF_8);
            if (lineas.isEmpty() || lineas.stream().allMatch(String::isBlank)) {
                throw new ArchivoInvalidoException("El archivo está vacío: " + archivo.getFileName());
            }
            return lineas;
        } catch (IOException e) {
            throw new ArchivoInvalidoException("No se pudo leer el archivo: " + e.getMessage(), e);
        }
    }
}
