package ec.edu.udla.soctriage.modelo;

/** IOC de tipo hash de archivo: MD5 (32), SHA-1 (40) o SHA-256 (64) caracteres hexadecimales. */
public class IndicadorHash extends Indicador {

    public IndicadorHash(String valor) {
        super(valor);
    }

    @Override
    public String getTipo() {
        return "HASH";
    }

    @Override
    public boolean esValido() {
        int n = valor.length();
        return (n == 32 || n == 40 || n == 64) && valor.matches("[0-9a-fA-F]+");
    }
}
