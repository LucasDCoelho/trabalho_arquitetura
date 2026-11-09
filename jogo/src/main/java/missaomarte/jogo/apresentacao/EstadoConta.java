package missaomarte.jogo.apresentacao;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import missaomarte.jogo.rede.ApiException;
import missaomarte.jogo.rede.ServicoOnline;

/**
 * Formulário de entrar/cadastrar. É também o destino do resultado da operação: uma resposta que chega
 * depois de a tela ser trocada só altera este objeto, sem tocar em recurso gráfico.
 */
public class EstadoConta implements ServicoOnline.Callback<String> {
    public static final int TAMANHO_MIN_SENHA = 8;
    /** Limite do contrato: 72 bytes em UTF-8 (72 caracteres se forem todos ASCII). */
    public static final int TAMANHO_MAX_SENHA = 72;

    private static final String PADRAO_NOME = "[\\p{L}\\p{N}][\\p{L}\\p{N} .-]{2,15}";

    public enum Modo { ENTRAR, CADASTRAR }

    public enum Campo { NOME, SENHA }

    /** O que deve ir ao servidor. */
    public record Envio(Modo modo, String nome, String senha) {
        @Override
        public String toString() {
            return "Envio[modo=" + modo + ", nome=" + nome + "]";
        }
    }

    private final StringBuilder nome = new StringBuilder();
    private final StringBuilder senha = new StringBuilder();
    private Modo modo = Modo.ENTRAR;
    private Campo campo = Campo.NOME;
    private boolean ocupado;
    private boolean concluido;
    private String erro = "";

    public void digitar(char c) {
        if (ocupado) {
            return;
        }
        if (campo == Campo.NOME) {
            digitarNome(c);
        } else {
            digitarSenha(c);
        }
    }

    private void digitarNome(char c) {
        boolean aceito = Character.isLetterOrDigit(c) || c == ' ' || c == '-' || c == '.';
        if (aceito && nome.length() < EstadoMenu.TAMANHO_MAX_NOME && !(c == ' ' && nome.length() == 0)) {
            nome.append(c);
        }
    }

    private void digitarSenha(char c) {
        if (Character.isISOControl(c) || Character.isSurrogate(c)) {
            return;
        }
        int bytes = (senha.toString() + c).getBytes(StandardCharsets.UTF_8).length;
        if (bytes <= TAMANHO_MAX_SENHA) {
            senha.append(c);
        }
    }

    public void apagar() {
        if (ocupado) {
            return;
        }
        StringBuilder alvo = campo == Campo.NOME ? nome : senha;
        if (alvo.length() > 0) {
            alvo.deleteCharAt(alvo.length() - 1);
        }
    }

    public void alternarModo() {
        if (!ocupado) {
            modo = modo == Modo.ENTRAR ? Modo.CADASTRAR : Modo.ENTRAR;
            erro = "";
        }
    }

    public void alternarCampo() {
        if (!ocupado) {
            campo = campo == Campo.NOME ? Campo.SENHA : Campo.NOME;
        }
    }

    /** Toque direto no campo; como o TAB, não muda nada durante um envio. */
    public void selecionarCampo(Campo novo) {
        if (!ocupado) {
            campo = novo;
        }
    }

    /**
     * Valida e, se estiver tudo certo, marca como ocupado, limpa a senha e devolve o envio.
     * Vazio se já há um envio em andamento ou se os dados são inválidos (nesse caso há mensagem de erro).
     */
    public Optional<Envio> prepararEnvio() {
        if (ocupado) {
            return Optional.empty();
        }
        String nomeLimpo = nome.toString().trim();
        if (!nomeLimpo.matches(PADRAO_NOME)) {
            erro = "O nome precisa de 3 a 16 caracteres e deve começar com letra ou número.";
            return Optional.empty();
        }
        // Só no cadastro: ao entrar, quem decide se a senha confere é o servidor. Vem antes do tamanho,
        // na mesma ordem do servidor; senha vazia cai na mensagem de tamanho.
        if (modo == Modo.CADASTRAR && senha.length() > 0 && senha.toString().isBlank()) {
            erro = "A senha não pode ser só de espaços.";
            return Optional.empty();
        }
        if (senha.length() < TAMANHO_MIN_SENHA) {
            erro = "A senha precisa de pelo menos 8 caracteres.";
            return Optional.empty();
        }
        Envio envio = new Envio(modo, nomeLimpo, senha.toString());
        senha.setLength(0);
        erro = "";
        ocupado = true;
        return Optional.of(envio);
    }

    @Override
    public void sucesso(String nomeConta) {
        ocupado = false;
        concluido = true;
        erro = "";
    }

    @Override
    public void falha(ApiException falha) {
        ocupado = false;
        erro = TextoTela.mensagem(falha.getMessage());
        campo = Campo.SENHA;
    }

    public Modo getModo() {
        return modo;
    }

    public Campo getCampo() {
        return campo;
    }

    public String getNome() {
        return nome.toString();
    }

    public String getSenhaMascarada() {
        return "*".repeat(senha.length());
    }

    public boolean isOcupado() {
        return ocupado;
    }

    /** A operação terminou bem: a tela pode voltar ao menu. */
    public boolean isConcluido() {
        return concluido;
    }

    public String getErro() {
        return erro;
    }
}
