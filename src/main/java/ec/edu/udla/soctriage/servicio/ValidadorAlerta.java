package ec.edu.udla.soctriage.servicio;

import ec.edu.udla.soctriage.excepciones.DatosInvalidosException;
import ec.edu.udla.soctriage.modelo.Alerta;
import ec.edu.udla.soctriage.modelo.Categoria;
import ec.edu.udla.soctriage.modelo.Indicador;
import ec.edu.udla.soctriage.modelo.IndicadorDominio;
import ec.edu.udla.soctriage.modelo.IndicadorHash;
import ec.edu.udla.soctriage.modelo.IndicadorIP;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Valida los campos de una alerta y construye el objeto {@link Alerta}.
 * Lo usan tanto el lector de CSV como el formulario de registro manual.
 */
public class ValidadorAlerta {

    public static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /** Número de columnas esperadas: id, fecha_hora, fuente, firma, ip_origen, ip_destino, cvss, confianza, categoria, iocs. */
    public static final int COLUMNAS = 10;

    /**
     * Valida todos los campos y devuelve la alerta. Si algo falla, lanza la excepción con un
     * mensaje claro para el usuario.
     */
    public Alerta construir(String id, String fechaHora, String fuente, String firma,
                            String ipOrigen, String ipDestino, String cvss, String confianza,
                            String categoria, String iocs, int linea) throws DatosInvalidosException {

        String idLimpio = requerido(id, "id", linea);
        LocalDateTime fecha = validarFecha(fechaHora, linea);
        String fuenteLimpia = requerido(fuente, "fuente", linea);
        String firmaLimpia = requerido(firma, "firma", linea);
        String origen = validarIp(ipOrigen, "IP de origen", linea);
        String destino = validarIp(ipDestino, "IP de destino", linea);
        double valorCvss = validarRango(cvss, "CVSS", 0.0, 10.0, linea);
        double valorConfianza = validarRango(confianza, "confianza", 0.0, 1.0, linea);

        Categoria cat;
        try {
            cat = Categoria.desdeTexto(categoria);
        } catch (IllegalArgumentException e) {
            throw new DatosInvalidosException(e.getMessage(), linea);
        }

        List<Indicador> indicadores = validarIocs(iocs, linea);
        return new Alerta(idLimpio, fecha, fuenteLimpia, firmaLimpia, origen, destino,
                valorCvss, valorConfianza, cat, indicadores);
    }

    private String requerido(String valor, String campo, int linea) throws DatosInvalidosException {
        if (valor == null || valor.isBlank()) {
            throw new DatosInvalidosException("el campo '" + campo + "' es obligatorio", linea);
        }
        return valor.trim();
    }

    private LocalDateTime validarFecha(String texto, int linea) throws DatosInvalidosException {
        String valor = requerido(texto, "fecha_hora", linea);
        try {
            return LocalDateTime.parse(valor, FORMATO_FECHA);
        } catch (DateTimeParseException e) {
            throw new DatosInvalidosException(
                    "fecha '" + valor + "' inválida; use el formato aaaa-MM-dd HH:mm", linea);
        }
    }

    private String validarIp(String texto, String campo, int linea) throws DatosInvalidosException {
        String valor = requerido(texto, campo, linea);
        if (!new IndicadorIP(valor).esValido()) {
            throw new DatosInvalidosException(campo + " '" + valor + "' no es una IPv4 válida", linea);
        }
        return valor;
    }

    private double validarRango(String texto, String campo, double min, double max, int linea)
            throws DatosInvalidosException {
        String valor = requerido(texto, campo, linea).replace(',', '.');
        double numero;
        try {
            numero = Double.parseDouble(valor);
        } catch (NumberFormatException e) {
            throw new DatosInvalidosException(campo + " '" + valor + "' no es un número", linea);
        }
        if (Double.isNaN(numero) || numero < min || numero > max) {
            throw new DatosInvalidosException(
                    campo + " = " + valor + " fuera de rango (debe estar entre " + min + " y " + max + ")", linea);
        }
        return numero;
    }

    /** IOC opcionales con formato TIPO:valor separados por ';' (por ejemplo HASH:abc…;DOMINIO:x.com). */
    private List<Indicador> validarIocs(String texto, int linea) throws DatosInvalidosException {
        List<Indicador> lista = new ArrayList<>();
        if (texto == null || texto.isBlank()) {
            return lista;
        }
        for (String parte : texto.split(";")) {
            String p = parte.trim();
            if (p.isEmpty()) continue;
            int sep = p.indexOf(':');
            if (sep <= 0) {
                throw new DatosInvalidosException("IOC '" + p + "' sin tipo (use TIPO:valor)", linea);
            }
            String tipo = p.substring(0, sep).trim().toUpperCase();
            String valor = p.substring(sep + 1).trim();
            Indicador ind = switch (tipo) {
                case "IP" -> new IndicadorIP(valor);
                case "HASH" -> new IndicadorHash(valor);
                case "DOMINIO" -> new IndicadorDominio(valor);
                default -> throw new DatosInvalidosException("tipo de IOC desconocido: " + tipo, linea);
            };
            if (!ind.esValido()) {   // llamada polimórfica: cada subclase valida a su manera
                throw new DatosInvalidosException("IOC inválido: " + ind, linea);
            }
            lista.add(ind);
        }
        return lista;
    }
}
