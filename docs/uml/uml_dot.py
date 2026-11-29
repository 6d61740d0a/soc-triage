"""Genera los diagramas de clases UML en Graphviz (dot) a partir de una especificación compacta."""
import html
import subprocess
import sys

AZUL = "#1F3A5F"


def clase(nombre, atributos=(), metodos=(), estereotipo=None, pendiente=False, abstracta=False):
    fondo = "#EEEEEE" if pendiente else "#F7F9FC"
    color = "#9E9E9E" if pendiente else AZUL
    texto = "#757575" if pendiente else "#111111"
    cab = ""
    if estereotipo:
        cab += f'<FONT POINT-SIZE="9" COLOR="{texto}">«{html.escape(estereotipo)}»</FONT><BR/>'
    nom = html.escape(nombre)
    nom = f"<I>{nom}</I>" if abstracta else nom
    cab += f'<B><FONT COLOR="{texto}">{nom}</FONT></B>'
    filas = [f'<TR><TD BGCOLOR="{"#E0E0E0" if pendiente else "#DCE6F2"}" ALIGN="CENTER">{cab}</TD></TR>']
    for grupo in (atributos, metodos):
        if grupo:
            cuerpo = "<BR ALIGN=\"LEFT\"/>".join(html.escape(x) for x in grupo) + '<BR ALIGN="LEFT"/>'
            filas.append(f'<TR><TD ALIGN="LEFT" BALIGN="LEFT"><FONT POINT-SIZE="9" COLOR="{texto}">{cuerpo}</FONT></TD></TR>')
    tabla = (f'<<TABLE BORDER="1" CELLBORDER="1" CELLSPACING="0" CELLPADDING="4" '
             f'COLOR="{color}" BGCOLOR="{fondo}">{"".join(filas)}</TABLE>>')
    return tabla


def flecha(tipo):
    return {
        "hereda": 'arrowhead=onormal, style=solid',
        "implementa": 'arrowhead=onormal, style=dashed',
        "compone": 'arrowtail=diamond, dir=back, arrowhead=none',
        "agrega": 'arrowtail=odiamond, dir=back, arrowhead=none',
        "asocia": 'arrowhead=vee',
        "usa": 'arrowhead=vee, style=dashed',
    }[tipo]


def generar(nombre, titulo, paquetes, relaciones, rankdir="TB"):
    lineas = [f'digraph "{nombre}" {{',
              f'  graph [rankdir={rankdir}, fontname="DejaVu Sans", fontsize=14, labelloc=t, '
              f'label="{titulo}", nodesep=0.35, ranksep=0.55, pad=0.2, dpi=150];',
              '  node [shape=plaintext, fontname="DejaVu Sans"];',
              f'  edge [fontname="DejaVu Sans", fontsize=9, color="{AZUL}"];']
    for i, (pnombre, clases) in enumerate(paquetes):
        lineas.append(f'  subgraph cluster_{i} {{ label="{pnombre}"; style="rounded,dashed"; color="#8899AA"; fontsize=11;')
        for cid, etiqueta in clases:
            lineas.append(f'    {cid} [label={etiqueta}];')
        lineas.append('  }')
    for origen, destino, tipo, etiqueta in relaciones:
        extra = f', label=" {etiqueta}"' if etiqueta else ""
        lineas.append(f'  {origen} -> {destino} [{flecha(tipo)}{extra}];')
    lineas.append('}')
    dot = "\n".join(lineas)
    with open(f"{nombre}.dot", "w", encoding="utf-8") as f:
        f.write(dot)
    subprocess.run(["dot", "-Tpng", f"{nombre}.dot", "-o", f"{nombre}.png"], check=True)


def modelo():
    paquetes = [
        ("modelo", [
            ("Alerta", clase("Alerta", ["- id : String", "- fechaHora : LocalDateTime", "- fuente : String",
                                         "- firma : String", "- ipOrigen : String", "- ipDestino : String",
                                         "- cvss : double", "- confianza : double"],
                             ["+ getHuella() : String", "+ getClaveCorrelacion() : String"])),
            ("Incidente", clase("Incidente", ["- id : String", "- fechaCreacion : LocalDateTime",
                                               "- ultimaAlerta : LocalDateTime", "- cvssMaximo : double",
                                               "- confianzaMaxima : double", "- criticidadActivo : int",
                                               "- duplicadosAbsorbidos : int", "- prioridad : double"],
                                ["+ agregarAlerta(a : Alerta, criticidad : int)", "+ registrarDuplicado()",
                                 "+ minutosEnCola(ahora) : long", "+ slaRestante(ahora) : long",
                                 "+ setPrioridad(p : double)"])),
            ("Indicador", clase("Indicador", ["# valor : String"],
                                ["+ getTipo() : String {abstract}", "+ esValido() : boolean {abstract}"],
                                abstracta=True, estereotipo="abstract")),
            ("IndicadorIP", clase("IndicadorIP", [], ["+ esValido() : boolean"])),
            ("IndicadorHash", clase("IndicadorHash", [], ["+ esValido() : boolean"])),
            ("IndicadorDominio", clase("IndicadorDominio", [], ["+ esValido() : boolean"])),
            ("Activo", clase("Activo", ["- ip : String", "- hostname : String", "- criticidad : int"])),
            ("Categoria", clase("Categoria", ["MALWARE, FUERZA_BRUTA, PHISHING,", "ESCANEO, EXFILTRACION,",
                                               "DENEGACION_SERVICIO, OTRO"],
                                ["+ desdeTexto(t : String) : Categoria"], estereotipo="enumeration")),
            ("Severidad", clase("Severidad", ["CRITICA, ALTA, MEDIA, BAJA", "- umbralMinimo : double",
                                               "- slaMinutos : int"],
                                ["+ desdePrioridad(p : double) : Severidad"], estereotipo="enumeration")),
            ("EstadoIncidente", clase("EstadoIncidente", ["EN_COLA, EN_ATENCION"], estereotipo="enumeration")),
        ]),
        ("excepciones", [
            ("DatosInvalidosException", clase("DatosInvalidosException", ["- linea : int"], ["+ getLinea() : int"])),
            ("ArchivoInvalidoException", clase("ArchivoInvalidoException")),
            ("ColaVaciaException", clase("ColaVaciaException")),
        ]),
        ("pendiente (entrega final)", [
            ("Analista", clase("Analista", estereotipo="pendiente", pendiente=True)),
            ("Turno", clase("Turno", estereotipo="pendiente", pendiente=True)),
        ]),
    ]
    relaciones = [
        ("Indicador", "IndicadorIP", "hereda_inv", None),
    ]
    # herencia: la flecha va de la subclase a la superclase
    relaciones = [
        ("IndicadorIP", "Indicador", "hereda", None),
        ("IndicadorHash", "Indicador", "hereda", None),
        ("IndicadorDominio", "Indicador", "hereda", None),
        ("Alerta", "Indicador", "compone", "indicadores 0..*"),
        ("Alerta", "Categoria", "asocia", None),
        ("Incidente", "Alerta", "agrega", "alertas 1..*"),
        ("Incidente", "Severidad", "asocia", None),
        ("Incidente", "EstadoIncidente", "asocia", None),
        ("Incidente", "Categoria", "asocia", None),
        ("Analista", "Turno", "asocia", None),
    ]
    generar("uml_modelo", "SOC-Triage · Progreso 2 · Paquetes modelo y excepciones", paquetes, relaciones)


def servicios():
    paquetes = [
        ("estructuras", [
            ("MI", clase("MonticuloIndexado<K,T>", ["- datos : List<T>", "- posiciones : Map<K,Integer>",
                                                   "- comparador : Comparator<T>"],
                         ["+ insertar(e : T)", "+ verMaximo() : T", "+ extraerMaximo() : T",
                          "+ obtener(clave : K) : T", "+ actualizar(clave : K)", "+ reconstruir()",
                          "+ enOrden() : List<T>", "+ verificarInvariantes() : boolean",
                          "- subir(i) / bajar(i) / intercambiar(i, j)"])),
            ("Ordenamiento", clase("Ordenamiento", [], ["+ mergeSort(lista, comparador) : List<T> {static}"],
                                   estereotipo="utilidad")),
        ]),
        ("servicio", [
            ("SocTriage", clase("SocTriage", [], ["+ cargarConfiguracion(carpeta : Path) : List<String>",
                                                  "+ reiniciar()"], estereotipo="fachada")),
            ("LectorCSV", clase("LectorCSV", [], ["+ leerAlertas(archivo : Path) : ResultadoLectura",
                                                  "+ leerActivos(archivo : Path) : List<Activo>",
                                                  "+ leerListaBlanca(archivo : Path) : List<String>"])),
            ("ValidadorAlerta", clase("ValidadorAlerta", [], ["+ construir(...) : Alerta"])),
            ("ResultadoLectura", clase("ResultadoLectura", ["- alertasValidas : List<Alerta>",
                                                            "- errores : List<DatosInvalidosException>"])),
            ("InventarioActivos", clase("InventarioActivos", ["- porIp : Map<String,Activo>"],
                                        ["+ criticidadDe(ip : String) : int"])),
            ("ListaBlanca", clase("ListaBlanca", ["- valores : Set<String>"], ["+ contiene(a : Alerta) : boolean"])),
            ("MotorCorrelacion", clase("MotorCorrelacion", ["- idsProcesados : Set<String>",
                                                            "- huellaVista : Map<String,LocalDateTime>",
                                                            "- incidentesAbiertos : Map<String,Incidente>"],
                                       ["+ procesar(lote : List<Alerta>) : ResumenIngesta"],
                                       estereotipo="Módulo 1")),
            ("ResumenIngesta", clase("ResumenIngesta", ["- recibidas, duplicadas, enListaBlanca : int",
                                                        "- creados : List<Incidente>"])),
            ("ObservadorIncidentes", clase("ObservadorIncidentes", [],
                                           ["+ incidenteCreado(i : Incidente)", "+ incidenteActualizado(i : Incidente)",
                                            "+ loteProcesado()"], estereotipo="interface")),
            ("GestorPriorizacion", clase("GestorPriorizacion", ["- reloj : LocalDateTime"],
                                         ["+ verSiguiente() : Incidente", "+ atenderSiguiente() : Incidente",
                                          "+ avanzarReloj(min : int)", "+ buscarPorId(id : String) : Incidente",
                                          "+ colaOrdenada() : List<Incidente>", "+ slaVencidos() : int"],
                                         estereotipo="Módulo 2")),
            ("EstrategiaPrioridad", clase("EstrategiaPrioridad", [],
                                          ["+ calcular(i : Incidente, ahora) : double"], estereotipo="interface")),
            ("PrioridadPonderada", clase("PrioridadPonderada", ["- pesoCvss = 0,5", "- pesoCriticidad = 0,3",
                                                                "- pesoConfianza = 0,2"])),
            ("AsignadorAnalistas", clase("AsignadorAnalistas", estereotipo="pendiente", pendiente=True)),
            ("GeneradorReportes", clase("GeneradorReportes", estereotipo="pendiente", pendiente=True)),
        ]),
        ("ui (Swing)", [
            ("VentanaPrincipal", clase("VentanaPrincipal", [], [], estereotipo="JFrame")),
            ("PanelIngesta", clase("PanelIngesta", [], ["+ cargarArchivo(archivo : Path)"], estereotipo="JPanel")),
            ("PanelPriorizacion", clase("PanelPriorizacion", [], ["+ atenderSiguiente()", "+ avanzarReloj(min)",
                                                                  "+ buscar(id)", "+ refrescar()"],
                                        estereotipo="JPanel")),
        ]),
    ]
    relaciones = [
        ("VentanaPrincipal", "PanelIngesta", "compone", None),
        ("VentanaPrincipal", "PanelPriorizacion", "compone", None),
        ("PanelIngesta", "SocTriage", "asocia", None),
        ("PanelPriorizacion", "GestorPriorizacion", "asocia", None),
        ("SocTriage", "LectorCSV", "compone", None),
        ("SocTriage", "ValidadorAlerta", "compone", None),
        ("SocTriage", "InventarioActivos", "compone", None),
        ("SocTriage", "ListaBlanca", "compone", None),
        ("SocTriage", "MotorCorrelacion", "compone", None),
        ("SocTriage", "GestorPriorizacion", "compone", None),
        ("LectorCSV", "ValidadorAlerta", "usa", "usa"),
        ("LectorCSV", "ResultadoLectura", "usa", "crea"),
        ("MotorCorrelacion", "InventarioActivos", "asocia", None),
        ("MotorCorrelacion", "ListaBlanca", "asocia", None),
        ("MotorCorrelacion", "Ordenamiento", "usa", "usa"),
        ("MotorCorrelacion", "ResumenIngesta", "usa", "crea"),
        ("MotorCorrelacion", "ObservadorIncidentes", "asocia", "notifica 0..*"),
        ("GestorPriorizacion", "ObservadorIncidentes", "implementa", None),
        ("GestorPriorizacion", "MI", "compone", "cola"),
        ("GestorPriorizacion", "EstrategiaPrioridad", "asocia", None),
        ("PrioridadPonderada", "EstrategiaPrioridad", "implementa", None),
        ("AsignadorAnalistas", "GestorPriorizacion", "usa", "consumirá"),
    ]
    generar("uml_servicios", "SOC-Triage · Progreso 2 · Estructuras, servicios e interfaz", paquetes, relaciones)


if __name__ == "__main__":
    modelo()
    servicios()
    print("ok")
