package ec.edu.udla.soctriage.ui;

import ec.edu.udla.soctriage.servicio.SocTriage;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.nio.file.Path;
import java.util.List;

/** Ventana principal: una pestaña por módulo funcional. */
public class VentanaPrincipal extends JFrame {

    private final PanelIngesta panelIngesta;
    private final PanelPriorizacion panelPriorizacion;
    private final JTabbedPane pestanias = new JTabbedPane();

    public VentanaPrincipal(SocTriage sistema, List<String> avisos) {
        super("SOC-Triage · Gestión de incidentes de ciberseguridad · Progreso 2");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        panelPriorizacion = new PanelPriorizacion(sistema.getPriorizacion());
        panelIngesta = new PanelIngesta(sistema, panelPriorizacion::refrescar);

        pestanias.addTab("1. Ingesta y correlación", panelIngesta);
        pestanias.addTab("2. Priorización", panelPriorizacion);
        add(pestanias, BorderLayout.CENTER);

        JLabel estado = new JLabel(String.format(" Activos en inventario: %d · Entradas en lista blanca: %d",
                sistema.getInventario().tamanio(), sistema.getListaBlanca().tamanio()));
        estado.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
        add(estado, BorderLayout.SOUTH);

        setMinimumSize(new Dimension(1100, 680));
        setSize(1280, 760);
        setLocationRelativeTo(null);

        if (!avisos.isEmpty()) {
            JOptionPane.showMessageDialog(this, String.join("\n", avisos), "Advertencia de configuración",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    public PanelIngesta getPanelIngesta() {
        return panelIngesta;
    }

    public PanelPriorizacion getPanelPriorizacion() {
        return panelPriorizacion;
    }

    public JTabbedPane getPestanias() {
        return pestanias;
    }

    public static VentanaPrincipal crear(Path carpetaDatos) {
        SocTriage sistema = new SocTriage();
        List<String> avisos = sistema.cargarConfiguracion(carpetaDatos);
        return new VentanaPrincipal(sistema, avisos);
    }
}
