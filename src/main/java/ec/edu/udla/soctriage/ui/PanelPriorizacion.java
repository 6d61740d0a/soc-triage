package ec.edu.udla.soctriage.ui;

import ec.edu.udla.soctriage.excepciones.ColaVaciaException;
import ec.edu.udla.soctriage.modelo.Alerta;
import ec.edu.udla.soctriage.modelo.Incidente;
import ec.edu.udla.soctriage.servicio.GestorPriorizacion;
import ec.edu.udla.soctriage.servicio.ValidadorAlerta;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Pantalla del MÓDULO 2: Priorización (triaje) de incidentes con el montículo indexado.
 */
public class PanelPriorizacion extends JPanel {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private final GestorPriorizacion gestor;

    private final JLabel lblReloj = new JLabel("–");
    private final JLabel lblEnCola = new JLabel("0");
    private final JLabel lblVencidos = new JLabel("0");
    private final JLabel lblAtendidos = new JLabel("0");
    private final JLabel lblSiguiente = new JLabel("La cola está vacía");
    private final JSpinner spnMinutos = new JSpinner(new SpinnerNumberModel(30, 1, 1440, 10));
    private final JTextField txtBuscar = new JTextField(10);

    private final DefaultTableModel modeloCola = new DefaultTableModel(new Object[]{
            "#", "Incidente", "Categoría", "IP origen", "Alertas", "CVSS", "Crit.", "Conf.",
            "En cola (min)", "Prioridad", "Severidad", "SLA restante"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final DefaultTableModel modeloAtendidos = new DefaultTableModel(new Object[]{
            "Orden", "Incidente", "Categoría", "IP origen", "Prioridad", "Severidad"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable tablaCola = new JTable(modeloCola);

    public PanelPriorizacion(GestorPriorizacion gestor) {
        this.gestor = gestor;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        add(crearCabecera(), BorderLayout.NORTH);

        tablaCola.setDefaultRenderer(Object.class, new Estilos.RenderSeveridad(10));
        tablaCola.setRowHeight(22);
        tablaCola.getColumnModel().getColumn(0).setMaxWidth(35);
        tablaCola.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tablaCola.getSelectedRow() >= 0) {
                    mostrarDetalle((String) modeloCola.getValueAt(tablaCola.getSelectedRow(), 1));
                }
            }
        });
        JScrollPane spCola = new JScrollPane(tablaCola);
        spCola.setBorder(Estilos.seccion("Cola de atención (montículo indexado, de mayor a menor urgencia) · doble clic = detalle"));

        JTable tablaAt = new JTable(modeloAtendidos);
        tablaAt.setDefaultRenderer(Object.class, new Estilos.RenderSeveridad(5));
        tablaAt.setRowHeight(22);
        JScrollPane spAt = new JScrollPane(tablaAt);
        spAt.setBorder(Estilos.seccion("Incidentes atendidos (en orden de extracción)"));

        JSplitPane division = new JSplitPane(JSplitPane.VERTICAL_SPLIT, spCola, spAt);
        division.setResizeWeight(0.7);
        division.setBorder(null);
        add(division, BorderLayout.CENTER);

        JLabel formula = new JLabel(gestor.getEstrategia().descripcion()
                + "   |   ≥80 CRÍTICA (SLA 15 min) · 60–79 ALTA (1 h) · 40–59 MEDIA (4 h) · <40 BAJA (24 h)");
        formula.setFont(formula.getFont().deriveFont(11f));
        add(formula, BorderLayout.SOUTH);
    }

    private JPanel crearCabecera() {
        JPanel cab = new JPanel(new BorderLayout(6, 6));

        JPanel fila1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JLabel titulo = new JLabel("Módulo 2 · Priorización de incidentes  ");
        titulo.setFont(Estilos.TITULO);
        titulo.setForeground(Estilos.AZUL);
        fila1.add(titulo);
        JButton btnAtender = new JButton("Atender siguiente");
        btnAtender.addActionListener(e -> atenderSiguiente());
        fila1.add(btnAtender);
        fila1.add(new JLabel("   Avanzar reloj:"));
        fila1.add(spnMinutos);
        fila1.add(new JLabel("min"));
        JButton btnAvanzar = new JButton("Aplicar envejecimiento");
        btnAvanzar.addActionListener(e -> avanzarReloj((Integer) spnMinutos.getValue()));
        fila1.add(btnAvanzar);
        fila1.add(new JLabel("   Buscar id:"));
        fila1.add(txtBuscar);
        JButton btnBuscar = new JButton("Buscar");
        btnBuscar.addActionListener(e -> buscar(txtBuscar.getText()));
        txtBuscar.addActionListener(e -> buscar(txtBuscar.getText()));
        fila1.add(btnBuscar);
        cab.add(fila1, BorderLayout.NORTH);

        JPanel indicadores = new JPanel(new GridLayout(1, 5, 6, 6));
        indicadores.add(tarjeta("Reloj del SOC (simulado)", lblReloj));
        indicadores.add(tarjeta("En cola", lblEnCola));
        indicadores.add(tarjeta("SLA vencidos", lblVencidos));
        indicadores.add(tarjeta("Atendidos", lblAtendidos));
        JPanel sig = tarjeta("Siguiente a atender (raíz del montículo)", lblSiguiente);
        indicadores.add(sig);
        cab.add(indicadores, BorderLayout.CENTER);
        return cab;
    }

    private static JPanel tarjeta(String titulo, JLabel valor) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Estilos.FONDO_TARJETA);
        p.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        JLabel t = new JLabel(titulo);
        t.setFont(t.getFont().deriveFont(11f));
        valor.setFont(Estilos.NUMERO.deriveFont(16f));
        valor.setForeground(Estilos.AZUL);
        p.add(t, BorderLayout.NORTH);
        p.add(valor, BorderLayout.CENTER);
        return p;
    }

    // ---------------------------------------------------------------- acciones

    public void atenderSiguiente() {
        try {
            Incidente inc = gestor.atenderSiguiente();
            refrescar();
            JOptionPane.showMessageDialog(this, String.format(
                            "Se asignó a atención el incidente %s%nCategoría: %s · Origen: %s%nPrioridad %.1f (%s)",
                            inc.getId(), inc.getCategoria(), inc.getIpOrigen(), inc.getPrioridad(), inc.getSeveridad()),
                    "Incidente atendido", JOptionPane.INFORMATION_MESSAGE);
        } catch (ColaVaciaException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Cola vacía", JOptionPane.WARNING_MESSAGE);
        }
    }

    public void avanzarReloj(int minutos) {
        try {
            gestor.avanzarReloj(minutos);
            refrescar();
        } catch (IllegalStateException | IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "No se puede avanzar el reloj",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    public void buscar(String id) {
        if (id == null || id.isBlank()) {
            JOptionPane.showMessageDialog(this, "Escriba un id de incidente, por ejemplo INC-0003.",
                    "Búsqueda", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Incidente inc = gestor.buscarPorId(id);
        if (inc == null) {
            JOptionPane.showMessageDialog(this, "No existe el incidente '" + id.trim()
                    + "' en la cola (puede que no exista o que ya haya sido atendido).",
                    "No encontrado", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<Incidente> orden = gestor.colaOrdenada();
        for (int i = 0; i < orden.size(); i++) {
            if (orden.get(i) == inc) {
                tablaCola.setRowSelectionInterval(i, i);
                tablaCola.scrollRectToVisible(tablaCola.getCellRect(i, 0, true));
            }
        }
        mostrarDetalle(inc.getId());
    }

    private void mostrarDetalle(String id) {
        Incidente inc = gestor.buscarPorId(id);
        if (inc == null) return;
        LocalDateTime ahora = gestor.getReloj();
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%s · %s · origen %s%n", inc.getId(), inc.getCategoria(), inc.getIpOrigen()));
        sb.append(String.format("Prioridad %.1f → %s · SLA restante %d min · en cola %d min%n",
                inc.getPrioridad(), inc.getSeveridad(), inc.slaRestante(ahora), inc.minutosEnCola(ahora)));
        sb.append(String.format("CVSS máx. %.1f · criticidad %d · confianza máx. %.2f · duplicados absorbidos %d%n%n",
                inc.getCvssMaximo(), inc.getCriticidadActivo(), inc.getConfianzaMaxima(), inc.getDuplicadosAbsorbidos()));
        sb.append("Alertas correlacionadas:\n");
        for (Alerta a : inc.getAlertas()) {
            sb.append(String.format("  %s  %s  %-28s → %-12s CVSS %.1f%n", a.getId(),
                    a.getFechaHora().format(ValidadorAlerta.FORMATO_FECHA), a.getFirma(), a.getIpDestino(), a.getCvss()));
        }
        JTextArea area = new JTextArea(sb.toString());
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Detalle del incidente " + inc.getId(),
                JOptionPane.PLAIN_MESSAGE);
    }

    /** Vuelve a dibujar la cola y los indicadores. */
    public void refrescar() {
        LocalDateTime ahora = gestor.getReloj();
        lblReloj.setText(ahora == null ? "–" : ahora.format(HORA));
        lblEnCola.setText(String.valueOf(gestor.tamanioCola()));
        lblVencidos.setText(ahora == null ? "0" : String.valueOf(gestor.slaVencidos()));
        lblAtendidos.setText(String.valueOf(gestor.getAtendidos().size()));

        modeloCola.setRowCount(0);
        List<Incidente> orden = gestor.colaOrdenada();
        int pos = 1;
        for (Incidente inc : orden) {
            long sla = inc.slaRestante(ahora);
            modeloCola.addRow(new Object[]{pos++, inc.getId(), inc.getCategoria(), inc.getIpOrigen(),
                    inc.getNumeroAlertas(), inc.getCvssMaximo(), inc.getCriticidadActivo(),
                    inc.getConfianzaMaxima(), inc.minutosEnCola(ahora), inc.getPrioridad(),
                    inc.getSeveridad(), sla < 0 ? "VENCIDO (" + (-sla) + " min)" : sla + " min"});
        }
        lblSiguiente.setText(orden.isEmpty() ? "La cola está vacía"
                : String.format("%s  P=%.1f  %s", orden.get(0).getId(), orden.get(0).getPrioridad(),
                orden.get(0).getSeveridad()));

        modeloAtendidos.setRowCount(0);
        int n = 1;
        for (Incidente inc : gestor.getAtendidos()) {
            modeloAtendidos.addRow(new Object[]{n++, inc.getId(), inc.getCategoria(), inc.getIpOrigen(),
                    inc.getPrioridad(), inc.getSeveridad()});
        }
    }
}
