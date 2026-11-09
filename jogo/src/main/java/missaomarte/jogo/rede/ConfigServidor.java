package missaomarte.jogo.rede;

/** Decide o endereço do servidor: propriedade do sistema, depois variável de ambiente, depois o padrão. */
public final class ConfigServidor {
    public static final String PADRAO = "http://localhost:8080";

    private ConfigServidor() {
    }

    public static String resolver(String propriedade, String ambiente) {
        String valor = normalizar(propriedade);
        if (valor == null) {
            valor = normalizar(ambiente);
        }
        return valor == null ? PADRAO : valor;
    }

    private static String normalizar(String valor) {
        if (valor == null) {
            return null;
        }
        String limpo = valor.trim();
        while (limpo.endsWith("/")) {
            limpo = limpo.substring(0, limpo.length() - 1);
        }
        return limpo.isEmpty() ? null : limpo;
    }
}
