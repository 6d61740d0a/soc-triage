# SOC-Triage

Sistema en Java para gestionar los incidentes de ciberseguridad de un Centro de Operaciones de Seguridad (SOC): recibe las alertas de las herramientas de detección, elimina duplicados, las agrupa en incidentes y los ordena por urgencia para que el analista atienda primero lo más grave.

Proyecto de **Programación III (ISWZ2102)** — Universidad de Las Américas, Quito.

## Integrantes

| Integrante | Responsabilidad principal |
|---|---|
| Miguel Torres | Módulo 2: montículo indexado (`MonticuloIndexado`), `GestorPriorizacion`, `PrioridadPonderada`, `PanelPriorizacion` |
| Mathias Zea | Módulo 1 (entrada): `LectorCSV`, `ValidadorAlerta`, indicadores de compromiso, excepciones, `PanelIngesta` |
| Maikel Cachimuel | Módulo 1 (proceso): `MotorCorrelacion`, `Ordenamiento` (Merge Sort), `ListaBlanca`, `InventarioActivos`, `VentanaPrincipal`, verificación funcional |

## Estado del avance (Progreso 2)

| Módulo | Estado |
|---|---|
| M1 · Ingesta, deduplicación y correlación de alertas | Implementado |
| M2 · Priorización (triaje) de incidentes | Implementado |
| Asignación de analistas, ciclo de vida completo, búsqueda por IOC, reportes | Pendiente para la entrega final |

## Requisitos

- JDK 17 o superior.
- NetBeans 17+ (o cualquier IDE con soporte Maven). No tiene dependencias externas.

## Cómo ejecutar

**En NetBeans:** *File → Open Project…*, elegir la carpeta `soc-triage` (NetBeans la reconoce como proyecto Maven) y pulsar *Run Project* (F6). La clase principal es `ec.edu.udla.soctriage.App`.

**Desde la terminal** (en la carpeta `soc-triage`):

```bash
mvn compile exec:java
# o, sin Maven:
javac -encoding UTF-8 -d target/classes $(find src -name "*.java")
java -cp target/classes ec.edu.udla.soctriage.App
```

> Ejecute siempre desde la carpeta raíz del proyecto para que el programa encuentre la carpeta `data/`.

## Verificación funcional

```bash
java -cp target/classes ec.edu.udla.soctriage.verificacion.VerificacionFuncional
```

Ejecuta los 15 casos del registro de verificación (VF01–VF15), imprime el resultado esperado frente al obtenido y genera `verificacion_resultados.tsv`.

## Datos de demostración (`data/`)

| Archivo | Uso |
|---|---|
| `alertas_normal.csv` | 22 alertas: caso normal con duplicados, correlaciones, lista blanca y baja confianza |
| `alertas_con_errores.csv` | 12 líneas, 9 con errores (IP, CVSS, confianza, fecha, categoría, columnas, IOC, id) |
| `alertas_vacio.csv` | Solo encabezado (caso de error) |
| `alertas_formato_incorrecto.csv` | Otro formato de archivo (caso de error) |
| `activos.csv` | Inventario de activos con su criticidad (1–4) |
| `lista_blanca.csv` | IPs y firmas benignas conocidas |

Formato del CSV de alertas:

```
id,fecha_hora,fuente,firma,ip_origen,ip_destino,cvss,confianza,categoria,iocs
ALR-005,2026-11-20 08:00,EDR,Ransomware.Encryptor,185.220.101.45,10.0.0.5,9.8,0.95,MALWARE,HASH:9f86…;DOMINIO:pago-rescate.onion.ws
```

## Guion sugerido para la demostración

1. Pestaña **1. Ingesta**: cargar `alertas_normal.csv` → 22 alertas generan 12 incidentes (45 % menos ruido). Revisar la bitácora.
2. Caso de error: cargar `alertas_con_errores.csv` (9 errores por línea) y `alertas_vacio.csv` (mensaje de error).
3. Formulario manual: escribir CVSS `12` → mensaje de validación.
4. Pestaña **2. Priorización**: la raíz del montículo es INC-0001 (ransomware, P = 100). *Atender siguiente* lo extrae.
5. *Aplicar envejecimiento* 60 min → los incidentes antiguos suben de prioridad y aparecen SLA vencidos.
6. Buscar `INC-0002` (detalle) y `INC-9999` (no encontrado).
7. En el código: `estructuras/MonticuloIndexado.java` (métodos `subir`, `bajar`, `intercambiar`, `actualizar`) y `servicio/MotorCorrelacion.java` (método `procesar`).

## Estructura

```
soc-triage/
├── pom.xml
├── data/                      # CSV de demostración
├── docs/
│   ├── uml/                   # diagramas de clases (.puml editable, .dot y .png)
│   └── capturas/              # capturas de la interfaz
└── src/main/java/ec/edu/udla/soctriage/
    ├── App.java
    ├── modelo/                # Alerta, Incidente, Indicador (+3 subclases), Activo, enums
    ├── estructuras/           # MonticuloIndexado, Ordenamiento (Merge Sort)
    ├── servicio/              # LectorCSV, ValidadorAlerta, MotorCorrelacion, GestorPriorizacion…
    ├── excepciones/           # DatosInvalidosException, ArchivoInvalidoException, ColaVaciaException
    ├── ui/                    # VentanaPrincipal, PanelIngesta, PanelPriorizacion (Swing)
    └── verificacion/          # VerificacionFuncional
```

Todos los datos son sintéticos; no se usan datos reales de ninguna organización.
