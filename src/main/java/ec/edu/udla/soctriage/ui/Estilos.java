package ec.edu.udla.soctriage.ui;

import ec.edu.udla.soctriage.modelo.Severidad;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;

/** Colores y utilidades visuales compartidas por los paneles. */
final class Estilos {

    static final Color AZUL = new Color(0x1F, 0x3A, 0x5F);
    static final Color FONDO_TARJETA = new Color(0xF4, 0xF6, 0xF9);
    static final Font TITULO = new Font(Font.SANS_SERIF, Font.BOLD, 15);
    static final Font NUMERO = new Font(Font.SANS_SERIF, Font.BOLD, 20);

    private Estilos() {
    }

    static Color colorSeveridad(Severidad s) {
        return switch (s) {
            case CRITICA -> new Color(0xF8, 0xD7, 0xDA);
            case ALTA -> new Color(0xFF, 0xE5, 0xCC);
            case MEDIA -> new Color(0xFF, 0xF3, 0xCD);
            case BAJA -> new Color(0xD4, 0xED, 0xDA);
        };
    }

    static Border seccion(String titulo) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(BorderFactory.createLineBorder(new Color(0xC8, 0xCF, 0xD8)), titulo),
                BorderFactory.createEmptyBorder(4, 6, 6, 6));
    }

    /** Pinta la fila según la severidad que está en la columna indicada. */
    static class RenderSeveridad extends DefaultTableCellRenderer {
        private final int columnaSeveridad;

        RenderSeveridad(int columnaSeveridad) {
            this.columnaSeveridad = columnaSeveridad;
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int fila, int col) {
            Component c = super.getTableCellRendererComponent(t, v, sel, foco, fila, col);
            Object sev = t.getModel().getValueAt(t.convertRowIndexToModel(fila), columnaSeveridad);
            if (!sel && sev instanceof Severidad s) {
                c.setBackground(colorSeveridad(s));
            } else if (!sel) {
                c.setBackground(Color.WHITE);
            }
            if (c instanceof JLabel l) {
                l.setHorizontalAlignment(v instanceof Number ? SwingConstants.RIGHT : SwingConstants.LEFT);
            }
            return c;
        }
    }
}
