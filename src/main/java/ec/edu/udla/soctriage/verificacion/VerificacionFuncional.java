package ec.edu.udla.soctriage.verificacion;

import ec.edu.udla.soctriage.estructuras.MonticuloIndexado;
import ec.edu.udla.soctriage.excepciones.ArchivoInvalidoException;
import ec.edu.udla.soctriage.excepciones.ColaVaciaException;
import ec.edu.udla.soctriage.excepciones.DatosInvalidosException;
import ec.edu.udla.soctriage.modelo.Alerta;
import ec.edu.udla.soctriage.modelo.Categoria;
import ec.edu.udla.soctriage.modelo.Incidente;
import ec.edu.udla.soctriage.servicio.GestorPriorizacion;
import ec.edu.udla.soctriage.servicio.PrioridadPonderada;
import ec.edu.udla.soctriage.servicio.ResultadoLectura;
import ec.edu.udla.soctriage.servicio.ResumenIngesta;
import ec.edu.udla.soctriage.servicio.SocTriage;
import ec.edu.udla.soctriage.servicio.ValidadorAlerta;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Registro de verificación funcional (sección 5 del informe).
 * Ejecuta cada caso, compara el resultado obtenido con el esperado e imprime la tabla.
 * Ejecutar desde la carpeta raíz del proyecto: java -cp target/classes ec.edu.udla.soctriage.verificacion.VerificacionFuncional
 */
public class VerificacionFuncional {

    private static final Path DATOS = Path.of("data");
    private static final List<String[]> filas = new ArrayList<>();
    private static PrintStream out;

    public static void main(String[] args) throws Exception {
        out = new PrintStream(System.out, true, StandardCharsets.UTF_8);

        // ------------------------------------------------------------- MÓDULO 1
        SocTriage s = sistemaNuevo();
        ResultadoLectura lec = s.getLector().leerAlertas(DATOS.resolve("alertas_normal.csv"));
        ResumenIngesta r = s.getMotor().procesar(lec.getAlertasValidas());
        caso("VF01", "M1 · Carga normal, deduplicación y correlación", "alertas_normal.csv (22 alertas)",
                "22 recibidas, 2 duplicadas, 2 en lista blanca, 1 baja confianza, 5 correlacionadas, 12 incidentes",
                String.format("%d recibidas, %d duplicadas, %d en lista blanca, %d baja confianza, %d correlacionadas, %d incidentes",
                        r.getRecibidas(), r.getDuplicadas(), r.getEnListaBlanca(), r.getBajaConfianza(),
                        r.getCorrelacionadas(), r.getCreados().size()),
                r.getRecibidas() == 22 && r.getDuplicadas() == 2 && r.getEnListaBlanca() == 2
                        && r.getBajaConfianza() == 1 && r.getCorrelacionadas() == 5 && r.getCreados().size() == 12);

        Incidente fb = s.getMotor().getHistorico().get(1);   // INC-0002 fuerza bruta
        caso("VF02", "M1 · Correlación por IP de origen y categoría (ventana 15 min)",
                "ALR-001, 003 y 004 desde 45.155.205.233 (08:20–08:30); ALR-002 repetida a las 08:21",
                "Un solo incidente INC-0002 con 3 alertas y 1 duplicado absorbido",
                String.format("%s con %d alertas y %d duplicado(s)", fb.getId(), fb.getNumeroAlertas(), fb.getDuplicadosAbsorbidos()),
                fb.getId().equals("INC-0002") && fb.getNumeroAlertas() == 3 && fb.getDuplicadosAbsorbidos() == 1);

        ResultadoLectura err = s.getLector().leerAlertas(DATOS.resolve("alertas_con_errores.csv"));
        String primeros = err.getErrores().isEmpty() ? "-" : "línea " + err.getErrores().get(0).getLinea()
                + ": " + err.getErrores().get(0).getMessage();
        caso("VF03", "M1 · Validación de datos incorrectos", "alertas_con_errores.csv (12 líneas: IP 300.12.5.1, CVSS 12, confianza 'alta', fecha dd/MM, …)",
                "3 alertas válidas y 9 errores con su número de línea; la carga no se detiene",
                String.format("%d válidas y %d errores; p. ej. %s", err.getAlertasValidas().size(), err.getErrores().size(), primeros),
                err.getAlertasValidas().size() == 3 && err.getErrores().size() == 9 && err.getErrores().get(0).getLinea() == 3);

        String msgVacio = excepcionArchivo(s, "alertas_vacio.csv");
        caso("VF04", "M1 · Archivo sin alertas", "alertas_vacio.csv (solo encabezado)",
                "Mensaje de error y no se crea ningún incidente",
                msgVacio, msgVacio.contains("no contiene alertas"));

        String msgFormato = excepcionArchivo(s, "alertas_formato_incorrecto.csv");
        String msgNoExiste = excepcionArchivo(s, "no_existe.csv");
        caso("VF05", "M1 · Archivo con otro formato o inexistente", "alertas_formato_incorrecto.csv y no_existe.csv",
                "Se rechazan ambos con un mensaje claro (encabezado no esperado / archivo no existe)",
                primeraLinea(msgFormato) + " | " + primeraLinea(msgNoExiste),
                msgFormato.contains("encabezado") && msgNoExiste.contains("no existe"));

        ResumenIngesta r2 = s.getMotor().procesar(lec.getAlertasValidas());
        caso("VF06", "M1 · Recarga del mismo archivo", "alertas_normal.csv por segunda vez",
                "Las 22 alertas se ignoran por id ya procesado; 0 incidentes nuevos",
                String.format("%d ignoradas por id repetido; %d incidentes nuevos", r2.getIdRepetido(), r2.getCreados().size()),
                r2.getIdRepetido() == 22 && r2.getCreados().isEmpty());

        String msgManual;
        try {
            new ValidadorAlerta().construir("ALR-M01", "2026-11-20 09:30", "EDR", "Test", "10.0.0.1",
                    "10.0.0.5", "abc", "0.9", "MALWARE", "", -1);
            msgManual = "se aceptó (incorrecto)";
        } catch (DatosInvalidosException e) {
            msgManual = e.getMessage();
        }
        caso("VF07", "M1 · Formulario manual con dato inválido", "CVSS = \"abc\"",
                "Se rechaza con mensaje: CVSS 'abc' no es un número", msgManual, msgManual.contains("no es un número"));

        // ------------------------------------------------------------- MÓDULO 2
        GestorPriorizacion g = s.getPriorizacion();
        PrioridadPonderada formula = new PrioridadPonderada();
        Incidente prueba = incidente("T-1", 9.8, 0.95, 4, LocalDateTime.of(2026, 11, 20, 8, 0));
        double p0 = formula.calcular(prueba, LocalDateTime.of(2026, 11, 20, 8, 0));
        double p300 = formula.calcular(incidente("T-2", 3.1, 0.6, 3, LocalDateTime.of(2026, 11, 20, 8, 0)),
                LocalDateTime.of(2026, 11, 20, 13, 0));
        caso("VF08", "M2 · Cálculo de prioridad y tope de envejecimiento",
                "a) CVSS 9,8, crit. 4, conf. 0,95, 0 min  b) CVSS 3,1, crit. 3, conf. 0,6, 300 min",
                "a) 100·(0,49+0,30+0,19) = 98,0 (CRÍTICA)  b) 50,0 + 20 (tope) = 70,0 (ALTA)",
                String.format("a) %.1f  b) %.1f", p0, p300), p0 == 98.0 && p300 == 70.0);

        List<Incidente> orden = g.colaOrdenada();
        Incidente primero = g.verSiguiente();
        boolean noCreciente = true;
        for (int i = 1; i < orden.size(); i++) {
            if (orden.get(i).getPrioridad() > orden.get(i - 1).getPrioridad()) noCreciente = false;
        }
        caso("VF09", "M2 · Orden de atención (raíz del montículo)", "Cola resultante de VF01 (12 incidentes, reloj 09:20)",
                "Raíz = INC-0001 ransomware (P=100); prioridades en orden no creciente",
                String.format("Raíz = %s (P=%.1f); orden no creciente: %s; invariantes: %s", primero.getId(),
                        primero.getPrioridad(), noCreciente ? "sí" : "no", g.invariantesCorrectas() ? "sí" : "no"),
                primero.getId().equals("INC-0001") && noCreciente && g.invariantesCorrectas());

        // empate: misma prioridad, gana el más antiguo
        MonticuloIndexado<String, Incidente> m = new MonticuloIndexado<>(GestorPriorizacion.POR_URGENCIA, Incidente::getId);
        Incidente nuevo = incidente("E-NUEVO", 3.1, 0.6, 3, LocalDateTime.of(2026, 11, 20, 9, 0));
        Incidente antiguo = incidente("E-ANTIGUO", 3.1, 0.6, 3, LocalDateTime.of(2026, 11, 20, 8, 0));
        nuevo.setPrioridad(50);
        antiguo.setPrioridad(50);
        m.insertar(nuevo);
        m.insertar(antiguo);
        String ganador = m.extraerMaximo().getId();
        caso("VF10", "M2 · Desempate por antigüedad", "Dos incidentes con P = 50,0 creados a las 09:00 y 08:00",
                "Se atiende primero el de las 08:00 (E-ANTIGUO)", "Se extrajo " + ganador, ganador.equals("E-ANTIGUO"));

        // increase-key: alerta correlacionada que sube la prioridad de un incidente bajo
        int posAntes = posicion(g.colaOrdenada(), "INC-0010");
        Alerta escalada = new ValidadorAlerta().construir("ALR-023", "2026-11-20 09:22", "WAF",
                "WebShell.Upload", "100.24.10.9", "10.0.0.5", "9.5", "0.90", "OTRO", "", -1);
        s.getMotor().procesar(List.of(escalada));
        int posDespues = posicion(g.colaOrdenada(), "INC-0010");
        Incidente inc10 = g.buscarPorId("INC-0010");
        caso("VF11", "M2 · Actualización de prioridad (increase-key)",
                "ALR-023 (CVSS 9,5 hacia srv-bd-clientes) correlacionada con INC-0010 de prioridad baja",
                "INC-0010 sube de la última posición a los primeros lugares; invariantes correctas",
                String.format("Posición %d → %d; P = %.1f (%s); invariantes: %s", posAntes, posDespues,
                        inc10.getPrioridad(), inc10.getSeveridad(), g.invariantesCorrectas() ? "sí" : "no"),
                posDespues < posAntes && posDespues <= 3 && g.invariantesCorrectas());

        double antesEnv = g.buscarPorId("INC-0012").getPrioridad();
        g.avanzarReloj(30);
        double despuesEnv = g.buscarPorId("INC-0012").getPrioridad();
        caso("VF12", "M2 · Envejecimiento al avanzar el reloj", "Avanzar el reloj 30 min; observar INC-0012 (escaneo, MEDIA)",
                "La prioridad de INC-0012 aumenta en +6 (2 por cada 10 min)",
                String.format("%.1f → %.1f", antesEnv, despuesEnv), Math.abs(despuesEnv - antesEnv - 6.0) < 1e-9);

        Incidente noExiste = g.buscarPorId("INC-9999");
        caso("VF13", "M2 · Búsqueda de incidente inexistente", "Buscar \"INC-9999\"",
                "Devuelve vacío y la interfaz muestra 'No existe el incidente'",
                noExiste == null ? "null (no encontrado)" : "encontrado (incorrecto)", noExiste == null);

        GestorPriorizacion vacio = new GestorPriorizacion(new PrioridadPonderada());
        String msgVaciaCola;
        try {
            vacio.atenderSiguiente();
            msgVaciaCola = "no lanzó excepción";
        } catch (ColaVaciaException e) {
            msgVaciaCola = e.getMessage();
        }
        caso("VF14", "M2 · Atender con la cola vacía", "Pulsar 'Atender siguiente' sin incidentes",
                "ColaVaciaException con mensaje; el programa no se cierra", msgVaciaCola,
                msgVaciaCola.startsWith("No hay incidentes"));

        // caso límite de volumen
        caso15();

        imprimir();
    }

    private static void caso15() {
        SocTriage s = sistemaNuevo();
        Random rnd = new Random(42);
        List<Alerta> lote = new ArrayList<>();
        LocalDateTime t0 = LocalDateTime.of(2026, 11, 20, 0, 0);
        Categoria[] cats = Categoria.values();
        for (int i = 0; i < 10_000; i++) {
            String origen = "45.155." + rnd.nextInt(4) + "." + rnd.nextInt(250);   // 1 000 orígenes posibles
            lote.add(new Alerta("V-" + i, t0.plusMinutes(rnd.nextInt(600)), "SIM", "Firma." + rnd.nextInt(50),
                    origen, "10.0.0." + (1 + rnd.nextInt(30)), Math.round(rnd.nextDouble() * 100) / 10.0,
                    Math.round(rnd.nextDouble() * 100) / 100.0, cats[rnd.nextInt(cats.length)], List.of()));
        }
        long ini = System.nanoTime();
        ResumenIngesta r = s.getMotor().procesar(lote);
        long ms = (System.nanoTime() - ini) / 1_000_000;
        GestorPriorizacion g = s.getPriorizacion();
        int n = g.tamanioCola();
        boolean inv = g.invariantesCorrectas();
        double anterior = Double.MAX_VALUE;
        boolean ordenOk = true;
        while (g.tamanioCola() > 0) {
            double p = g.atenderSiguiente().getPrioridad();
            if (p > anterior) ordenOk = false;
            anterior = p;
        }
        caso("VF15", "M1 + M2 · Caso límite de volumen", "10 000 alertas sintéticas (semilla 42) en un solo lote",
                "Se procesan en menos de 2 s; montículo válido; extracción en orden no creciente",
                String.format("%d incidentes (%d correlacionadas, %d duplicadas) en %d ms; invariantes: %s; orden de extracción correcto: %s",
                        n, r.getCorrelacionadas(), r.getDuplicadas(), ms, inv ? "sí" : "no", ordenOk ? "sí" : "no"),
                r.getRecibidas() == 10_000 && ms < 2000 && inv && ordenOk);
    }

    // --------------------------------------------------------------------- utilidades

    private static SocTriage sistemaNuevo() {
        SocTriage s = new SocTriage();
        s.cargarConfiguracion(DATOS);
        return s;
    }

    private static String excepcionArchivo(SocTriage s, String nombre) {
        try {
            s.getLector().leerAlertas(DATOS.resolve(nombre));
            return "se aceptó (incorrecto)";
        } catch (ArchivoInvalidoException e) {
            return e.getMessage();
        }
    }

    private static String primeraLinea(String texto) {
        int i = texto.indexOf('\n');
        return i < 0 ? texto : texto.substring(0, i);
    }

    private static Incidente incidente(String id, double cvss, double conf, int crit, LocalDateTime t) {
        Alerta a = new Alerta(id + "-A", t, "SIM", "Prueba", "1.1.1.1", "10.0.0.1", cvss, conf, Categoria.OTRO, List.of());
        return new Incidente(id, a, crit);
    }

    private static int posicion(List<Incidente> lista, String id) {
        for (int i = 0; i < lista.size(); i++) {
            if (lista.get(i).getId().equals(id)) return i + 1;
        }
        return -1;
    }

    private static void caso(String id, String func, String entrada, String esperado, String obtenido, boolean cumple) {
        filas.add(new String[]{id, func, entrada, esperado, obtenido, cumple ? "Sí" : "No"});
    }

    private static void imprimir() {
        int ok = 0;
        for (String[] f : filas) {
            out.println("──────────────────────────────────────────────────────────────");
            out.println(f[0] + " · " + f[1]);
            out.println("  Entrada  : " + f[2]);
            out.println("  Esperado : " + f[3]);
            out.println("  Obtenido : " + f[4]);
            out.println("  Cumple   : " + f[5]);
            if (f[5].equals("Sí")) ok++;
        }
        out.println("──────────────────────────────────────────────────────────────");
        out.printf("Resultado: %d de %d casos cumplen.%n", ok, filas.size());
        // salida en formato separado por tabuladores para pegar en el informe
        try (PrintStream tsv = new PrintStream("verificacion_resultados.tsv", StandardCharsets.UTF_8)) {
            for (String[] f : filas) tsv.println(String.join("\t", f));
        } catch (java.io.IOException e) {
            out.println("No se pudo escribir verificacion_resultados.tsv: " + e.getMessage());
        }
    }
}
