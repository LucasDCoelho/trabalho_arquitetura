package missaomarte.jogo.telas;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import java.util.List;
import missaomarte.dominio.Asteroide;
import missaomarte.dominio.EntidadeMapa;
import missaomarte.dominio.Inimigo;
import missaomarte.dominio.Limites;
import missaomarte.dominio.Missao;
import missaomarte.dominio.Nave;
import missaomarte.dominio.Passageiro;
import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.dominio.partida.Partida;
import missaomarte.jogo.MissaoMarteGame;
import missaomarte.jogo.apresentacao.GradeTela;
import missaomarte.jogo.apresentacao.Interpolador;
import missaomarte.jogo.apresentacao.SessaoPartida;
import missaomarte.jogo.apresentacao.SomJogo;
import missaomarte.jogo.apresentacao.TeclasJogo;
import missaomarte.jogo.recursos.Recursos;

/** Tela da partida. Traduz teclas em comandos e desenha o estado; toda regra está em {@code Partida}. */
public class TelaPartida extends TelaBase {
    private static final float DURACAO_PASSO = 0.12f;
    private static final float DURACAO_PISCAR = 0.5f;
    private static final float ESPERA_FIM = 1.6f;
    private static final float PAINEL_X = 730f;

    private final SessaoPartida sessao;
    private final Partida partida;
    private final GradeTela grade;
    private final Interpolador naveVisual;
    private float piscar;
    private float tempoAposFim;

    public TelaPartida(MissaoMarteGame jogo, SessaoPartida sessao) {
        super(jogo);
        this.sessao = sessao;
        this.partida = sessao.getPartida();
        Limites limites = partida.getMissao().getLimites();
        this.grade = new GradeTela(limites, 40, 40, 640, 640);
        Nave nave = partida.getMissao().getNave();
        this.naveVisual = new Interpolador(DURACAO_PASSO, nave.getPosicao().x(), nave.getPosicao().y());
    }

    @Override
    protected InputProcessor criarEntrada() {
        return new InputAdapter() {
            @Override
            public boolean keyDown(int tecla) {
                if (tecla == Keys.M) {
                    recursos.alternarMudo();
                    return true;
                }
                if (sessao.encerrada()) {
                    return false;
                }
                return TeclasJogo.comandoPara(tecla).map(comando -> {
                    List<SomJogo> sons = sessao.processar(comando);
                    sons.forEach(recursos::tocar);
                    Nave nave = partida.getMissao().getNave();
                    naveVisual.irPara(nave.getPosicao().x(), nave.getPosicao().y());
                    if (sessao.colidiuNoUltimoTurno()) {
                        piscar = DURACAO_PISCAR;
                    }
                    return true;
                }).orElse(false);
            }
        };
    }

    @Override
    protected void desenhar(float delta) {
        if (atualizarETrocouDeTela(delta)) {
            return;
        }
        Missao missao = partida.getMissao();

        batch.begin();
        desenharFundo(grade.getOrigemX(), grade.getOrigemY(), grade.getLargura(), grade.getAltura());
        batch.end();

        desenharGradeEPainel();

        batch.begin();
        desenharNaCelula(recursos.textura(Recursos.PLATAFORMA), Missao.PLATAFORMA.x(), Missao.PLATAFORMA.y());
        for (Passageiro p : missao.getPassageiros()) {
            desenharEntidade(recursos.passageiro(p.getTipo()), p);
        }
        for (Asteroide a : missao.getAsteroides()) {
            desenharEntidade(recursos.textura(Recursos.ASTEROIDE), a);
        }
        for (Inimigo i : missao.getInimigos()) {
            desenharEntidade(recursos.textura(Recursos.INIMIGO), i);
        }
        boolean vermelho = piscar > 0 && ((int) (piscar * 16)) % 2 == 0;
        batch.setColor(vermelho ? VERMELHO : Color.WHITE);
        desenharNaCelula(recursos.textura(Recursos.NAVE), naveVisual.getX(), naveVisual.getY());
        batch.setColor(Color.WHITE);

        desenharHud();
        if (sessao.encerrada()) {
            desenharFaixaFinal();
        }
        batch.end();
    }

    private boolean atualizarETrocouDeTela(float delta) {
        naveVisual.atualizar(delta);
        piscar = Math.max(0, piscar - delta);
        if (sessao.encerrada()) {
            tempoAposFim += delta;
            if (tempoAposFim >= ESPERA_FIM) {
                jogo.trocarTela(new TelaResultado(jogo, sessao));
                return true;
            }
        }
        return false;
    }

    private void desenharGradeEPainel() {
        ativarTransparencia();
        formas.begin(ShapeType.Filled);
        formas.setColor(0f, 0f, 0f, 0.55f);
        formas.rect(PAINEL_X - 10, 40, 520, 640);
        formas.end();

        formas.begin(ShapeType.Line);
        formas.setColor(1f, 1f, 1f, 0.08f);
        float c = grade.getCelula();
        for (int i = 1; i < grade.getLimites().largura(); i++) {
            float x = grade.getOrigemX() + i * c;
            formas.line(x, grade.getOrigemY(), x, grade.getOrigemY() + grade.getAltura());
        }
        for (int j = 1; j < grade.getLimites().altura(); j++) {
            float y = grade.getOrigemY() + j * c;
            formas.line(grade.getOrigemX(), y, grade.getOrigemX() + grade.getLargura(), y);
        }
        formas.setColor(1f, 0.82f, 0.25f, 0.6f);
        formas.rect(grade.getOrigemX(), grade.getOrigemY(), grade.getLargura(), grade.getAltura());
        formas.end();
    }

    private void desenharEntidade(Texture textura, EntidadeMapa entidade) {
        desenharNaCelula(textura, entidade.getPosicao().x(), entidade.getPosicao().y());
    }

    private void desenharNaCelula(Texture textura, float mapaX, float mapaY) {
        float c = grade.getCelula();
        float margem = c * 0.08f;
        batch.draw(textura, grade.telaX(mapaX) + margem, grade.telaY(mapaY) + margem, c - 2 * margem, c - 2 * margem);
    }

    private void desenharHud() {
        BitmapFont f = recursos.fonteTexto();
        Nave nave = partida.getMissao().getNave();
        int aBordo = nave.getPassageirosABordo().size();
        float x = PAINEL_X + 10;

        texto(recursos.fonteTitulo(), "MISSÃO MARTE", x, 660, AMARELO);
        texto(f, "Piloto: " + partida.getPiloto(), x, 590, Color.WHITE);
        texto(f, "Dificuldade: " + nome(partida.getDificuldade()), x, 560, CINZA);
        texto(f, "Pontos: " + partida.getPontuacao(), x, 520, partida.getPontuacao() <= 5 ? VERMELHO : VERDE);
        texto(f, "Vidas:", x, 485, Color.WHITE);
        for (int i = 0; i < nave.getVidas(); i++) {
            batch.draw(recursos.textura(Recursos.VIDA), x + 80 + i * 30, 465, 24, 24);
        }
        texto(f, String.format("A bordo: %d/%d", aBordo, nave.getCapacidade()), x, 450, Color.WHITE);
        texto(f, "Restantes no mapa: " + partida.getMissao().getPassageiros().size(), x, 420, Color.WHITE);
        texto(f, String.format("Posição: (%d, %d)", nave.getPosicao().x(), nave.getPosicao().y()), x, 390, CINZA);

        float y = 330;
        boolean primeira = true;
        for (String msg : sessao.getMensagens()) {
            texto(f, msg, x, y, primeira ? AMARELO : CINZA);
            primeira = false;
            y -= 28;
        }

        texto(f, "WASD/setas: mover   C/Espaço: embarcar", x, 110, CINZA);
        texto(f, "M: som " + (recursos.isMudo() ? "(mudo)" : "(ligado)") + "   ESC/Q: abortar", x, 82, CINZA);
    }

    private void desenharFaixaFinal() {
        String titulo = partida.getEstado() == EstadoPartida.VITORIA ? "MISSÃO CUMPRIDA!" : "FIM DE JOGO";
        Color cor = partida.getEstado() == EstadoPartida.VITORIA ? VERDE : VERMELHO;
        texto(recursos.fonteTitulo(), titulo, grade.getOrigemX() + 40, grade.getOrigemY() + grade.getAltura() / 2 + 20, cor);
    }
}
