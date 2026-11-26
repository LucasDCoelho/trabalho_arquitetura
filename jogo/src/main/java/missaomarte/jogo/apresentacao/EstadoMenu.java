package missaomarte.jogo.apresentacao;

import missaomarte.aplicacao.GeradorMissao;
import missaomarte.dominio.Dificuldade;

/** Dados do formulário do menu (nome, dificuldade, tamanho do mapa) com suas validações. */
public class EstadoMenu {
    public static final int TAMANHO_MAX_NOME = 16;
    public static final int RAIO_PADRAO = 5;
    public static final int RAIO_MAXIMO = 8;
    public static final String PILOTO_PADRAO = "Piloto Anônimo";

    private final StringBuilder nome = new StringBuilder();
    private Dificuldade dificuldade = Dificuldade.MEDIO;
    private int raio = RAIO_PADRAO;
    private ModoVisao visao = ModoVisao.CLASSICA_2D;

    public void alternarVisao() {
        visao = visao.proxima();
    }

    public ModoVisao getVisao() {
        return visao;
    }

    public void digitar(char c) {
        boolean aceito = Character.isLetterOrDigit(c) || c == ' ' || c == '-' || c == '.';
        if (aceito && nome.length() < TAMANHO_MAX_NOME && !(c == ' ' && nome.length() == 0)) {
            nome.append(c);
        }
    }

    public void apagar() {
        if (nome.length() > 0) {
            nome.deleteCharAt(nome.length() - 1);
        }
    }

    public void proximaDificuldade() {
        Dificuldade[] todas = Dificuldade.values();
        dificuldade = todas[(dificuldade.ordinal() + 1) % todas.length];
        ajustarRaio();
    }

    public void dificuldadeAnterior() {
        Dificuldade[] todas = Dificuldade.values();
        dificuldade = todas[(dificuldade.ordinal() + todas.length - 1) % todas.length];
        ajustarRaio();
    }

    public void aumentarMapa() {
        raio = Math.min(RAIO_MAXIMO, raio + 1);
    }

    public void diminuirMapa() {
        raio = Math.max(GeradorMissao.raioMinimo(dificuldade), raio - 1);
    }

    private void ajustarRaio() {
        raio = Math.max(raio, GeradorMissao.raioMinimo(dificuldade));
    }

    public String getNomeDigitado() {
        return nome.toString();
    }

    public String nomeDoPiloto() {
        String n = nome.toString().trim();
        return n.isEmpty() ? PILOTO_PADRAO : n;
    }

    /** Com uma conta conectada, o piloto é a conta; sem ela, o nome digitado. */
    public String pilotoDaPartida(String nomeConta) {
        return nomeConta == null || nomeConta.isBlank() ? nomeDoPiloto() : nomeConta;
    }

    public Dificuldade getDificuldade() {
        return dificuldade;
    }

    public int getRaio() {
        return raio;
    }
}
