package ec.edu.udla.soctriage.modelo;

/** IOC de tipo nombre de dominio (por ejemplo, login-seguro.xyz). */
public class IndicadorDominio extends Indicador {

    public IndicadorDominio(String valor) {
        super(valor);
    }

    @Override
    public String getTipo() {
        return "DOMINIO";
    }

    @Override
    public boolean esValido() {
        return valor.length() <= 253
                && valor.matches("(?i)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,}");
    }
}
