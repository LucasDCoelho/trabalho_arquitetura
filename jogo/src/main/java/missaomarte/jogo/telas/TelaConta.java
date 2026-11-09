package missaomarte.jogo.telas;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import missaomarte.jogo.MissaoMarteGame;
import missaomarte.jogo.apresentacao.EstadoConta;
import missaomarte.jogo.rede.ServicoOnline;

/** Entrar, cadastrar ou sair da conta. Toda regra está em {@link EstadoConta} e {@link ServicoOnline}. */
public class TelaConta extends TelaBase {
    private final EstadoConta estado = new EstadoConta();
    private final ServicoOnline online;
    private float relogioCursor;
    /** O S que encerra a sessão também gera um caractere: ele não pode cair no formulário que reaparece. */
    private boolean ignorarCaractereDoS;

    public TelaConta(MissaoMarteGame jogo) {
        super(jogo);
        this.online = jogo.getOnline();
    }

    @Override
    protected InputProcessor criarEntrada() {
        return new InputAdapter() {
            @Override
            public boolean keyDown(int tecla) {
                if (tecla == Keys.ESCAPE) {
                    if (estado.isOcupado()) {
                        online.cancelarAutenticacao();
                    }
                    jogo.trocarTela(new TelaMenu(jogo));
                    return true;
                }
                return online.estaConectado() ? teclaConectado(tecla) : teclaFormulario(tecla);
            }

            @Override
            public boolean keyUp(int tecla) {
                if (tecla == Keys.S) {
                    ignorarCaractereDoS = false;
                }
                return false;
            }

            @Override
            public boolean keyTyped(char caractere) {
                if (ignorarCaractereDoS || online.estaConectado()) {
                    return false;
                }
                estado.digitar(caractere);
                return true;
            }
        };
    }

    private boolean teclaConectado(int tecla) {
        if (tecla != Keys.S) {
            return false;
        }
        online.sair();
        ignorarCaractereDoS = true;
        return true;
    }

    private boolean teclaFormulario(int tecla) {
        switch (tecla) {
            case Keys.F3 -> estado.alternarModo();
            case Keys.TAB -> estado.alternarCampo();
            case Keys.ENTER, Keys.NUMPAD_ENTER -> enviar();
            case Keys.BACKSPACE -> estado.apagar();
            default -> {
                return false;
            }
        }
        return true;
    }

    private void enviar() {
        estado.prepararEnvio().ifPresent(envio -> {
            if (envio.modo() == EstadoConta.Modo.CADASTRAR) {
                online.cadastrar(envio.nome(), envio.senha(), estado);
            } else {
                online.entrar(envio.nome(), envio.senha(), estado);
            }
        });
    }

    @Override
    protected void desenhar(float delta) {
        // A troca acontece aqui, e não no callback: só a tela ativa desenha, então uma resposta
        // que chega depois de o jogador sair desta tela não muda a tela de ninguém.
        if (estado.isConcluido()) {
            jogo.trocarTela(new TelaMenu(jogo));
            return;
        }
        relogioCursor += delta;
        batch.begin();
        desenharFundo(0, 0, MissaoMarteGame.LARGURA_MUNDO, MissaoMarteGame.ALTURA_MUNDO);
        if (online.estaConectado()) {
            desenharConectado();
        } else {
            desenharFormulario();
        }
        batch.end();
    }

    private void desenharConectado() {
        BitmapFont f = recursos.fonteTexto();
        textoCentralizado(recursos.fonteTitulo(), "SUA CONTA", 610, AMARELO);
        textoCentralizado(f, "Conectado como " + online.getNomeConta(), 450, VERDE);
        textoCentralizado(f, "S sair da conta  ·  ESC voltar", 150, CINZA);
    }

    private void desenharFormulario() {
        BitmapFont f = recursos.fonteTexto();
        boolean cadastro = estado.getModo() == EstadoConta.Modo.CADASTRAR;
        boolean noNome = estado.getCampo() == EstadoConta.Campo.NOME;

        textoCentralizado(recursos.fonteTitulo(), cadastro ? "CRIAR CONTA" : "ENTRAR", 610, AMARELO);
        textoCentralizado(f, cadastro ? "Nome de 3 a 16 caracteres; senha com pelo menos 8."
                : "Entre para enviar suas partidas ao ranking online.", 550, CINZA);
        textoCentralizado(f, rotulo("Nome", estado.getNome(), noNome), 450, noNome ? Color.WHITE : CINZA);
        textoCentralizado(f, rotulo("Senha", estado.getSenhaMascarada(), !noNome), 400, noNome ? CINZA : Color.WHITE);

        if (estado.isOcupado()) {
            textoCentralizado(f, "Conectando...", 320, AMARELO);
        } else {
            textoCentralizadoQuebrado(f, estado.getErro(), 320, VERMELHO);
        }
        textoCentralizado(f, cadastro ? "ENTER cadastrar" : "ENTER entrar", 200, VERDE);
        textoCentralizado(f, "F3 entrar/cadastrar  ·  TAB trocar de campo  ·  ESC voltar", 150, CINZA);
    }

    private String rotulo(String nome, String valor, boolean ativo) {
        String cursor = ativo && !estado.isOcupado() && ((int) (relogioCursor * 2)) % 2 == 0 ? "_" : " ";
        return nome + ":  " + valor + cursor;
    }
}
