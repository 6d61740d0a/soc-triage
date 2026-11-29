package ec.edu.udla.soctriage;

import ec.edu.udla.soctriage.ui.VentanaPrincipal;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Path;

/**
 * Punto de entrada de SOC-Triage.
 * Ejecutar desde la carpeta raíz del proyecto para que encuentre la carpeta "data".
 */
public class App {

    public static void main(String[] args) {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            // si Nimbus no está disponible se usa el aspecto por defecto
        }
        Path datos = Path.of(args.length > 0 ? args[0] : "data");
        SwingUtilities.invokeLater(() -> VentanaPrincipal.crear(datos).setVisible(true));
    }
}
