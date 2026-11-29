package ec.edu.udla.soctriage.modelo;

/** IOC de tipo dirección IPv4 (cuatro octetos entre 0 y 255). */
public class IndicadorIP extends Indicador {

    public IndicadorIP(String valor) {
        super(valor);
    }

    @Override
    public String getTipo() {
        return "IP";
    }

    @Override
    public boolean esValido() {
        String[] partes = valor.split("\\.", -1);
        if (partes.length != 4) {
            return false;
        }
        for (String parte : partes) {
            if (parte.isEmpty() || parte.length() > 3 || !parte.chars().allMatch(Character::isDigit)) {
                return false;
            }
            int octeto = Integer.parseInt(parte);
            if (octeto < 0 || octeto > 255) {
                return false;
            }
        }
        return true;
    }
}
