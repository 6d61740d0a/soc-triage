package ec.edu.udla.soctriage.ui;

import ec.edu.udla.soctriage.excepciones.ArchivoInvalidoException;
import ec.edu.udla.soctriage.excepciones.DatosInvalidosException;
import ec.edu.udla.soctriage.modelo.Alerta;
import ec.edu.udla.soctriage.modelo.Categoria;
import ec.edu.udla.soctriage.modelo.Incidente;
import ec.edu.udla.soctriage.servicio.MotorCorrelacion;
import ec.edu.udla.soctriage.servicio.ResultadoLectura;
import ec.edu.udla.soctriage.servicio.ResumenIngesta;
import ec.edu.udla.soctriage.servicio.SocTriage;
import ec.edu.udla.soctriage.servicio.ValidadorAlerta;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.File;
import java.nio.file.Path;
import java.util.List;

/**
 * Pantalla del MÓDULO 1: Ingesta, deduplicación y correlación de alertas.
 * Entrada: archivo CSV o formulario manual. Salida: resumen, incidentes generados, errores y bitácora.
 */
public class PanelIngesta extends JPanel {

    private final SocTriage sistema;
    private final Runnable alCambiar;

    // formulario
    private final JTextField txtId = new JTextField("ALR-M001");
    // fecha por defecto coherente con los datos de demostración (alertas_normal.csv)
    private final JTextField txtFecha = new JTextField("2026-11-20 09:25");
    private final JTextField txtFuente = new JTextField("EDR");
    private final JTextField txtFirma = new JTextField("Ransomware.Encryptor");
    private final JTextField txtOrigen = new JTextField("185.220.101.45");
    private final JTextField txtDestino = new JTextField("10.0.0.5");
    private final JTextField txtCvss = new JTextField("9.8");
    private final JTextField txtConfianza = new JTextField("0.95");
    private final JComboBox<Categoria> cmbCategoria = new JComboBox<>(Categoria.values());
    private final JTextField txtIocs = new JTextField("");

    // resumen
    private final JLabel lblArchivo = new JLabel("Ningún archivo cargado");
    private final JLabel lblRecibidas = numero();
    private final JLabel lblInvalidas = numero();
    private final JLabel lblDuplicadas = numero();
    private final JLabel lblBlanca = numero();
    private final JLabel lblBajaConf = numero();
    private final JLabel lblCorrelacionadas = numero();
    private final JLabel lblNuevos = numero();
    private final JLabel lblReduccion = numero();

    private final DefaultTableModel modeloIncidentes = new DefaultTableModel(
            new Object[]{"Incidente", "Categoría", "IP origen", "Alertas", "Duplicados", "CVSS máx.", "Criticidad", "Prioridad", "Severidad"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final DefaultTableModel modeloErrores = new DefaultTableModel(new Object[]{"Línea", "Error de validación"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTextArea txtBitacora = new JTextArea();
    private final JTabbedPane pestanias = new JTabbedPane();

    public PanelIngesta(SocTriage sistema, Runnable alCambiar) {
        this.sistema = sistema;
        this.alCambiar = alCambiar;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        add(crearBarra(), BorderLayout.NORTH);

        JSplitPane division = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, crearFormulario(), crearResultados());
        division.setDividerLocation(330);
        division.setBorder(null);
        add(division, BorderLayout.CENTER);
    }

    private JPanel crearBarra() {
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton btnCargar = new JButton("Cargar alertas (CSV)…");
        btnCargar.addActionListener(e -> elegirArchivo());
        JButton btnReiniciar = new JButton("Reiniciar sistema");
        btnReiniciar.addActionListener(e -> reiniciar());
        JLabel titulo = new JLabel("Módulo 1 · Ingesta, deduplicación y correlación  ");
        titulo.setFont(Estilos.TITULO);
        titulo.setForeground(Estilos.AZUL);
        barra.add(titulo);
        barra.add(btnCargar);
        barra.add(btnReiniciar);
        barra.add(lblArchivo);
        return barra;
    }

    private JPanel crearFormulario() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(Estilos.seccion("Registrar alerta manual"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(3, 3, 3, 3);
        g.fill = GridBagConstraints.HORIZONTAL;
        Object[][] campos = {
                {"Id de alerta", txtId}, {"Fecha y hora", txtFecha}, {"Fuente", txtFuente},
                {"Firma", txtFirma}, {"IP de origen", txtOrigen}, {"IP de destino", txtDestino},
                {"CVSS (0–10)", txtCvss}, {"Confianza (0–1)", txtConfianza},
                {"Categoría", cmbCategoria}, {"IOC (TIPO:valor;…)", txtIocs}};
        int fila = 0;
        for (Object[] c : campos) {
            g.gridx = 0;
            g.gridy = fila;
            g.weightx = 0;
            form.add(new JLabel((String) c[0]), g);
            g.gridx = 1;
            g.weightx = 1;
            form.add((java.awt.Component) c[1], g);
            fila++;
        }
        JButton btnRegistrar = new JButton("Validar y registrar alerta");
        btnRegistrar.addActionListener(e -> registrarManual());
        g.gridx = 0;
        g.gridy = fila++;
        g.gridwidth = 2;
        g.insets = new Insets(10, 3, 3, 3);
        form.add(btnRegistrar, g);

        JTextArea ayuda = new JTextArea("Formato de fecha: aaaa-MM-dd HH:mm\n"
                + "Reglas: duplicado si se repite firma + origen + destino en ≤ "
                + MotorCorrelacion.VENTANA_DEDUPLICACION_MIN + " min; se correlaciona si coincide "
                + "IP de origen y categoría en ≤ " + MotorCorrelacion.VENTANA_CORRELACION_MIN + " min.");
        ayuda.setEditable(false);
        ayuda.setLineWrap(true);
        ayuda.setWrapStyleWord(true);
        ayuda.setOpaque(false);
        ayuda.setFont(ayuda.getFont().deriveFont(11f));
        g.gridy = fila++;
        form.add(ayuda, g);

        g.gridy = fila;
        g.weighty = 1;
        form.add(new JPanel(), g);
        return form;
    }

    private JPanel crearResultados() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));

        JPanel tarjetas = new JPanel(new GridLayout(2, 4, 6, 6));
        tarjetas.setBorder(Estilos.seccion("Resumen del último lote"));
        tarjetas.add(tarjeta("Recibidas", lblRecibidas));
        tarjetas.add(tarjeta("Inválidas", lblInvalidas));
        tarjetas.add(tarjeta("Duplicadas", lblDuplicadas));
        tarjetas.add(tarjeta("Lista blanca", lblBlanca));
        tarjetas.add(tarjeta("Baja confianza", lblBajaConf));
        tarjetas.add(tarjeta("Correlacionadas", lblCorrelacionadas));
        tarjetas.add(tarjeta("Incidentes nuevos", lblNuevos));
        tarjetas.add(tarjeta("Reducción de ruido", lblReduccion));
        panel.add(tarjetas, BorderLayout.NORTH);

        JTable tablaInc = new JTable(modeloIncidentes);
        tablaInc.setDefaultRenderer(Object.class, new Estilos.RenderSeveridad(8));
        tablaInc.setAutoCreateRowSorter(true);
        tablaInc.setRowHeight(22);
        JTable tablaErr = new JTable(modeloErrores);
        tablaErr.getColumnModel().getColumn(0).setMaxWidth(60);
        tablaErr.setRowHeight(22);
        txtBitacora.setEditable(false);
        txtBitacora.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        pestanias.addTab("Incidentes generados", new JScrollPane(tablaInc));
        pestanias.addTab("Errores de validación", new JScrollPane(tablaErr));
        pestanias.addTab("Bitácora", new JScrollPane(txtBitacora));
        panel.add(pestanias, BorderLayout.CENTER);
        return panel;
    }

    private static JLabel numero() {
        JLabel l = new JLabel("–");
        l.setFont(Estilos.NUMERO);
        l.setForeground(Estilos.AZUL);
        return l;
    }

    private static JPanel tarjeta(String titulo, JLabel valor) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Estilos.FONDO_TARJETA);
        p.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        JLabel t = new JLabel(titulo);
        t.setFont(t.getFont().deriveFont(11f));
        p.add(t);
        p.add(valor);
        return p;
    }

    // ---------------------------------------------------------------- acciones

    private void elegirArchivo() {
        JFileChooser fc = new JFileChooser(new File("data"));
        fc.setFileFilter(new FileNameExtensionFilter("Archivos CSV", "csv"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            cargarArchivo(fc.getSelectedFile().toPath());
        }
    }

    /** Público para poder invocarlo en la verificación y en las capturas. */
    public void cargarArchivo(Path archivo) {
        ResultadoLectura lectura;
        try {
            lectura = sistema.getLector().leerAlertas(archivo);
        } catch (ArchivoInvalidoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "No se pudo cargar el archivo",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        lblArchivo.setText("Archivo: " + archivo.getFileName() + " (" + lectura.getLineasLeidas() + " líneas)");
        modeloErrores.setRowCount(0);
        for (DatosInvalidosException err : lectura.getErrores()) {
            modeloErrores.addRow(new Object[]{err.getLinea(), err.getMessage()});
        }
        ResumenIngesta r = sistema.getMotor().procesar(lectura.getAlertasValidas());
        mostrarResumen(r, lectura.getErrores().size());
        if (!lectura.getErrores().isEmpty()) {
            pestanias.setSelectedIndex(1);
        }
    }

    private void registrarManual() {
        try {
            Alerta a = sistema.getValidador().construir(txtId.getText(), txtFecha.getText(), txtFuente.getText(),
                    txtFirma.getText(), txtOrigen.getText(), txtDestino.getText(), txtCvss.getText(),
                    txtConfianza.getText(), ((Categoria) cmbCategoria.getSelectedItem()).name(), txtIocs.getText(), -1);
            ResumenIngesta r = sistema.getMotor().procesar(List.of(a));
            mostrarResumen(r, 0);
            String resultado = r.getBitacora().isEmpty() ? "Procesada." : r.getBitacora().get(0);
            JOptionPane.showMessageDialog(this, "Alerta válida.\n" + resultado, "Alerta registrada",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (DatosInvalidosException e) {
            JOptionPane.showMessageDialog(this, "Corrija el dato e intente de nuevo:\n• " + e.getMessage(),
                    "Dato inválido", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void reiniciar() {
        int r = JOptionPane.showConfirmDialog(this, "¿Borrar todas las alertas e incidentes cargados?",
                "Reiniciar", JOptionPane.YES_NO_OPTION);
        if (r == JOptionPane.YES_OPTION) {
            sistema.reiniciar();
            modeloIncidentes.setRowCount(0);
            modeloErrores.setRowCount(0);
            txtBitacora.setText("");
            for (JLabel l : new JLabel[]{lblRecibidas, lblInvalidas, lblDuplicadas, lblBlanca, lblBajaConf,
                    lblCorrelacionadas, lblNuevos, lblReduccion}) {
                l.setText("–");
            }
            lblArchivo.setText("Ningún archivo cargado");
            alCambiar.run();
        }
    }

    private void mostrarResumen(ResumenIngesta r, int invalidas) {
        lblRecibidas.setText(String.valueOf(r.getRecibidas() + invalidas));
        lblInvalidas.setText(String.valueOf(invalidas));
        lblDuplicadas.setText(String.valueOf(r.getDuplicadas() + r.getIdRepetido()));
        lblBlanca.setText(String.valueOf(r.getEnListaBlanca()));
        lblBajaConf.setText(String.valueOf(r.getBajaConfianza()));
        lblCorrelacionadas.setText(String.valueOf(r.getCorrelacionadas()));
        lblNuevos.setText(String.valueOf(r.getCreados().size()));
        lblReduccion.setText(String.format("%.0f %%", r.getReduccionRuido()));

        modeloIncidentes.setRowCount(0);
        for (Incidente inc : sistema.getMotor().getHistorico()) {
            modeloIncidentes.addRow(new Object[]{inc.getId(), inc.getCategoria(), inc.getIpOrigen(),
                    inc.getNumeroAlertas(), inc.getDuplicadosAbsorbidos(), inc.getCvssMaximo(),
                    inc.getCriticidadActivo(), inc.getPrioridad(), inc.getSeveridad()});
        }
        StringBuilder sb = new StringBuilder();
        r.getBitacora().forEach(l -> sb.append(l).append('\n'));
        txtBitacora.setText(sb.toString());
        txtBitacora.setCaretPosition(0);
        alCambiar.run();
    }
}
