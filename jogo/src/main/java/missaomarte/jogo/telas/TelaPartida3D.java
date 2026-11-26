package missaomarte.jogo.telas;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import missaomarte.dominio.Asteroide;
import missaomarte.dominio.Direcao;
import missaomarte.dominio.EntidadeMapa;
import missaomarte.dominio.Inimigo;
import missaomarte.dominio.Limites;
import missaomarte.dominio.Missao;
import missaomarte.dominio.Nave;
import missaomarte.dominio.Passageiro;
import missaomarte.dominio.Posicao;
import missaomarte.dominio.TipoPassageiro;
import missaomarte.dominio.partida.Comando;
import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.dominio.partida.Partida;
import missaomarte.jogo.MissaoMarteGame;
import missaomarte.jogo.apresentacao.AtitudeNave;
import missaomarte.jogo.apresentacao.CameraOrbita;
import missaomarte.jogo.apresentacao.CameraOrbita.Ponto;
import missaomarte.jogo.apresentacao.ControlesToque;
import missaomarte.jogo.apresentacao.GradeTela;
import missaomarte.jogo.apresentacao.Interpolador;
import missaomarte.jogo.apresentacao.JoystickDirecional;
import missaomarte.jogo.apresentacao.LayoutsToque;
import missaomarte.jogo.apresentacao.LayoutsToque.AcaoPartida;
import missaomarte.jogo.apresentacao.SessaoPartida;
import missaomarte.jogo.apresentacao.SomJogo;
import missaomarte.jogo.apresentacao.TeclasJogo;
import missaomarte.jogo.apresentacao.Tremor;
import missaomarte.jogo.recursos.Modelos3D;
import missaomarte.jogo.recursos.Recursos;

/**
 * Partida em 3D sobre o mesmo motor da {@link TelaPartida}: teclas e toques viram os mesmos {@link Comando}s,
 * e {@link SessaoPartida} cuida de regras, sons, mensagens e ranking. Esta tela só desenha.
 *
 * <p>Ordem de cada quadro: céu estrelado (SpriteBatch) → limpa o depth buffer → cena 3D (ModelBatch) →
 * HUD, minimapa e botões (SpriteBatch/ShapeRenderer). O {@link ModelBatch} e os {@link Modelos3D} são desta
 * tela e são liberados no {@link #dispose()}.
 */
public class TelaPartida3D extends TelaBase {
    private static final float DURACAO_PASSO = 0.18f;
    private static final float DURACAO_PASSO_INIMIGO = 0.28f;
    private static final float DURACAO_PISCAR = 0.6f;
    private static final float ESPERA_FIM = 2.2f;
    private static final float ALTURA_VOO = 0.55f;
    private static final int ROCHAS_DECORATIVAS = 36;
    private static final Color FUNDO_PAINEL = new Color(0.02f, 0.02f, 0.06f, 0.6f);
    private static final Color MINI_PROFESSOR = new Color(0.35f, 0.55f, 1f, 1f);
    private static final Color MINI_ENGENHEIRO = new Color(1f, 0.6f, 0.15f, 1f);
    private static final Color MINI_CACADOR = new Color(0.8f, 0.3f, 1f, 1f);

    private final SessaoPartida sessao;
    private final Partida partida;
    private final Limites limites;
    private final CameraOrbita orbita;
    private final AtitudeNave atitude = new AtitudeNave();
    private final Tremor tremor = new Tremor();
    private final Interpolador naveVisual;
    private final Map<Inimigo, Interpolador> inimigosVisuais = new IdentityHashMap<>();
    private final GradeTela minimapa;
    private final ControlesToque<AcaoPartida> toqueComSom = LayoutsToque.partida3d(false);
    private final JoystickDirecional joystick = LayoutsToque.joystickPartida3d();
    private final ControlesToque<AcaoPartida> toqueMudo = LayoutsToque.partida3d(true);

    private final PerspectiveCamera camera3d = new PerspectiveCamera(55f, MissaoMarteGame.LARGURA_MUNDO, MissaoMarteGame.ALTURA_MUNDO);
    private final ModelBatch modelBatch = new ModelBatch();
    private final Environment ambiente = new Environment();
    private final Modelos3D modelos;
    private final List<ModelInstance> cenario = new ArrayList<>();
    private final ModelInstance nave;
    private final ModelInstance plataforma;
    private final Map<EntidadeMapa, ModelInstance> instancias = new IdentityHashMap<>();
    private final Vector3 direcao = new Vector3();

    private float tempo;
    private float piscar;
    private float tempoAposFim;

    public TelaPartida3D(MissaoMarteGame jogo, SessaoPartida sessao) {
        super(jogo);
        this.sessao = sessao;
        this.partida = sessao.getPartida();
        Missao missao = partida.getMissao();
        this.limites = missao.getLimites();
        this.orbita = new CameraOrbita(limites);
        Nave n = missao.getNave();
        this.naveVisual = new Interpolador(DURACAO_PASSO, n.getPosicao().x(), n.getPosicao().y());
        this.minimapa = new GradeTela(limites, 1086, 516, 174, 174);

        ambiente.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.42f, 0.36f, 0.4f, 1f));
        ambiente.add(new DirectionalLight().set(1f, 0.93f, 0.82f, -0.45f, -1f, -0.35f));
        ambiente.add(new DirectionalLight().set(0.25f, 0.18f, 0.35f, 0.6f, -0.4f, 0.8f));
        camera3d.near = 0.1f;
        camera3d.far = 200f;

        this.modelos = new Modelos3D(limites);
        cenario.add(new ModelInstance(modelos.solo));
        cenario.add(new ModelInstance(modelos.grade));
        cenario.add(new ModelInstance(modelos.borda));
        espalharRochas();
        this.plataforma = new ModelInstance(modelos.plataforma);
        Ponto p = CameraOrbita.paraMundo(Missao.PLATAFORMA.x(), Missao.PLATAFORMA.y(), 0);
        plataforma.transform.setToTranslation(p.x(), p.y(), p.z());
        this.nave = new ModelInstance(modelos.nave);
    }

    /** Pedras fora do mapa, sempre no mesmo lugar (semente fixa), para o chão não parecer vazio. */
    private void espalharRochas() {
        Random sorteio = new Random(7);
        for (int i = 0; i < ROCHAS_DECORATIVAS; i++) {
            float x;
            float y;
            do {
                x = limites.minX() - 7 + sorteio.nextFloat() * (limites.largura() + 14);
                y = limites.minY() - 7 + sorteio.nextFloat() * (limites.altura() + 14);
            } while (x > limites.minX() - 1.2f && x < limites.maxX() + 1.2f && y > limites.minY() - 1.2f && y < limites.maxY() + 1.2f);
            ModelInstance rocha = new ModelInstance(modelos.rocha);
            float escala = 0.5f + sorteio.nextFloat() * 1.4f;
            Ponto p = CameraOrbita.paraMundo(x, y, -0.05f);
            rocha.transform.setToTranslation(p.x(), p.y(), p.z()).rotate(Vector3.Y, sorteio.nextFloat() * 360f).scale(escala, escala, escala);
            cenario.add(rocha);
        }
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
                if (tecla == Keys.V || tecla == Keys.TAB) {
                    orbita.alternar();
                    return true;
                }
                return TeclasJogo.comandoPara(tecla).map(TelaPartida3D.this::executar).orElse(false);
            }

            @Override
            public boolean touchDown(int telaX, int telaY, int ponteiro, int botao) {
                if (controlesNaTela) {
                    Vector2 mundo = paraMundo(telaX, telaY);
                    if (joystick.tocar(ponteiro, mundo.x, mundo.y)) {
                        return true;
                    }
                }
                return acaoNoToque(controles(), telaX, telaY).map(acao -> switch (acao) {
                    case SOM -> {
                        recursos.alternarMudo();
                        yield true;
                    }
                    case CAMERA -> {
                        orbita.alternar();
                        yield true;
                    }
                    default -> executar(acao.comando().orElseThrow());
                }).orElse(false);
            }

            @Override
            public boolean touchDragged(int telaX, int telaY, int ponteiro) {
                if (!controlesNaTela) {
                    return false;
                }
                Vector2 mundo = paraMundo(telaX, telaY);
                return joystick.arrastar(ponteiro, mundo.x, mundo.y);
            }

            @Override
            public boolean touchUp(int telaX, int telaY, int ponteiro, int botao) {
                return joystick.soltar(ponteiro);
            }
        };
    }

    private ControlesToque<AcaoPartida> controles() {
        return recursos.isMudo() ? toqueMudo : toqueComSom;
    }

    /** Caminho único de tecla e toque até o motor; depois do fim, nada é processado. */
    private boolean executar(Comando comando) {
        if (sessao.encerrada()) {
            return false;
        }
        comando.direcao().ifPresent(atitude::apontarPara);
        List<SomJogo> sons = sessao.processar(comando);
        sons.forEach(recursos::tocar);
        Nave n = partida.getMissao().getNave();
        naveVisual.irPara(n.getPosicao().x(), n.getPosicao().y());
        for (Inimigo i : partida.getMissao().getInimigos()) {
            visualDe(i).irPara(i.getPosicao().x(), i.getPosicao().y());
        }
        if (sessao.colidiuNoUltimoTurno()) {
            piscar = DURACAO_PISCAR;
            tremor.disparar();
        }
        return true;
    }

    private Interpolador visualDe(Inimigo inimigo) {
        return inimigosVisuais.computeIfAbsent(inimigo,
                i -> new Interpolador(DURACAO_PASSO_INIMIGO, i.getPosicao().x(), i.getPosicao().y()));
    }

    @Override
    protected void desenhar(float delta) {
        if (atualizarETrocouDeTela(delta)) {
            return;
        }
        batch.begin();
        desenharFundo(0, 0, MissaoMarteGame.LARGURA_MUNDO, MissaoMarteGame.ALTURA_MUNDO);
        batch.end();

        Gdx.gl.glClear(GL20.GL_DEPTH_BUFFER_BIT);
        posicionarCamera();
        modelBatch.begin(camera3d);
        modelBatch.render(cenario, ambiente);
        modelBatch.render(plataforma, ambiente);
        desenharEntidades();
        if (!(piscar > 0 && ((int) (piscar * 14)) % 2 == 0)) {
            posicionarNave();
            modelBatch.render(nave, ambiente);
        }
        modelBatch.end();

        desenharPaineis();
        batch.begin();
        desenharHud();
        if (sessao.encerrada()) {
            desenharFaixaFinal();
        }
        batch.end();
        desenharMinimapa();
        desenharBotoes(controles(), null);
        desenharJoystick(joystick);
    }

    /** Passo do joystick; se a nave não saiu do lugar (borda), o joystick para de repetir. */
    private void passoDoJoystick(Direcao direcao) {
        Posicao antes = partida.getMissao().getNave().getPosicao();
        executar(JoystickDirecional.comandoDe(direcao));
        if (partida.getMissao().getNave().getPosicao().equals(antes)) {
            joystick.travar();
        }
    }

    private boolean atualizarETrocouDeTela(float delta) {
        joystick.atualizar(delta).ifPresent(this::passoDoJoystick);
        tempo += delta;
        naveVisual.atualizar(delta);
        inimigosVisuais.values().forEach(v -> v.atualizar(delta));
        atitude.atualizar(delta);
        orbita.atualizar(delta);
        tremor.atualizar(delta);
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

    private void posicionarCamera() {
        Ponto olho = orbita.olho(naveVisual.getX(), naveVisual.getY());
        Ponto alvo = orbita.alvo(naveVisual.getX(), naveVisual.getY());
        float tx = tremor.deslocamentoX();
        float ty = tremor.deslocamentoY();
        camera3d.position.set(olho.x() + tx, olho.y() + ty, olho.z());
        camera3d.direction.set(direcao.set(alvo.x() + tx, alvo.y() + ty, alvo.z()).sub(camera3d.position).nor());
        camera3d.up.set(Vector3.Y);
        camera3d.update();
    }

    /** Flutua, aponta para onde andou e inclina na curva; ao vencer sobe, ao perder afunda. */
    private void posicionarNave() {
        float altura = ALTURA_VOO + 0.07f * (float) Math.sin(tempo * 2.4f);
        if (sessao.encerrada()) {
            altura += partida.getEstado() == EstadoPartida.VITORIA ? tempoAposFim * tempoAposFim * 2.5f : -tempoAposFim * 0.25f;
        }
        Ponto p = CameraOrbita.paraMundo(naveVisual.getX(), naveVisual.getY(), Math.max(0.12f, altura));
        nave.transform.setToTranslation(p.x(), p.y(), p.z())
                .rotate(Vector3.Y, atitude.getRumo())
                .rotate(Vector3.Z, atitude.getInclinacao());
    }

    private void desenharEntidades() {
        Missao missao = partida.getMissao();
        int indice = 0;
        for (Passageiro p : missao.getPassageiros()) {
            ModelInstance m = instancia(p, modelos.passageiro(p.getTipo()));
            Ponto w = CameraOrbita.paraMundo(p.getPosicao().x(), p.getPosicao().y(), 0.03f * (float) Math.sin(tempo * 3f + indice++));
            m.transform.setToTranslation(w.x(), w.y(), w.z()).rotate(Vector3.Y, tempo * 40f);
            modelBatch.render(m, ambiente);
        }
        for (Asteroide a : missao.getAsteroides()) {
            ModelInstance m = instancia(a, modelos.asteroide);
            float escala = 0.85f + 0.3f * ((indice++ * 37) % 10) / 10f;
            Ponto w = CameraOrbita.paraMundo(a.getPosicao().x(), a.getPosicao().y(), 0.35f);
            m.transform.setToTranslation(w.x(), w.y(), w.z())
                    .rotate(Vector3.Y, tempo * 25f + indice * 50f).rotate(Vector3.X, tempo * 18f).scale(escala, escala, escala);
            modelBatch.render(m, ambiente);
        }
        Model modeloInimigo = partida.getDificuldade().inimigosCacam() ? modelos.cacador : modelos.inimigo;
        for (Inimigo i : missao.getInimigos()) {
            ModelInstance m = instancia(i, modeloInimigo);
            Interpolador v = visualDe(i);
            Ponto w = CameraOrbita.paraMundo(v.getX(), v.getY(), 0.5f + 0.1f * (float) Math.sin(tempo * 3.3f + indice++));
            m.transform.setToTranslation(w.x(), w.y(), w.z()).rotate(Vector3.Y, tempo * 90f);
            modelBatch.render(m, ambiente);
        }
    }

    private ModelInstance instancia(EntidadeMapa entidade, Model modelo) {
        return instancias.computeIfAbsent(entidade, e -> new ModelInstance(modelo));
    }

    private void desenharPaineis() {
        ativarTransparencia();
        formas.begin(ShapeType.Filled);
        formas.setColor(FUNDO_PAINEL);
        formas.rect(14, 516, 380, 190);
        formas.rect(410, 650, 660, 56);
        formas.rect(minimapa.getOrigemX() - 6, minimapa.getOrigemY() - 6, minimapa.getLargura() + 12, minimapa.getAltura() + 12);
        if (!controlesNaTela) {
            formas.rect(14, 14, 700, 40);
        }
        if (sessao.encerrada()) {
            formas.rect(0, 330, MissaoMarteGame.LARGURA_MUNDO, 100);
        }
        formas.end();
    }

    private void desenharHud() {
        BitmapFont f = recursos.fonteTexto();
        Nave n = partida.getMissao().getNave();
        float x = 28;
        texto(f, partida.getPiloto() + "  ·  " + nome(partida.getDificuldade()), x, 696, AMARELO);
        texto(f, "Pontos: " + partida.getPontuacao(), x, 660, partida.getPontuacao() <= 5 ? VERMELHO : VERDE);
        texto(f, "Vidas:", x, 626, Color.WHITE);
        for (int i = 0; i < n.getVidas(); i++) {
            batch.draw(recursos.textura(Recursos.VIDA), x + 80 + i * 30, 606, 24, 24);
        }
        texto(f, String.format("A bordo: %d/%d   ·   No mapa: %d", n.getPassageirosABordo().size(), n.getCapacidade(),
                partida.getMissao().getPassageiros().size()), x, 592, Color.WHITE);
        texto(f, "Câmera: " + (orbita.getModo() == CameraOrbita.Modo.PERSEGUICAO ? "perseguição" : "panorâmica"), x, 558, CINZA);

        List<String> mensagens = sessao.getMensagens();
        if (!mensagens.isEmpty()) {
            texto(f, mensagens.get(0), 424, 690, AMARELO);
            if (mensagens.size() > 1) {
                texto(f, mensagens.get(1), 424, 664, CINZA);
            }
        }
        if (!controlesNaTela) {
            texto(f, "WASD mover · C embarcar · V câmera · M som " + (recursos.isMudo() ? "(mudo)" : "(ligado)") + " · ESC abortar",
                    26, 44, CINZA);
        }
    }

    /** Minimapa no canto: na perseguição a câmera não mostra o mapa inteiro. */
    private void desenharMinimapa() {
        Missao missao = partida.getMissao();
        float c = minimapa.getCelula();
        ativarTransparencia();
        formas.begin(ShapeType.Filled);
        formas.setColor(0.35f, 0.14f, 0.08f, 0.85f);
        formas.rect(minimapa.getOrigemX(), minimapa.getOrigemY(), minimapa.getLargura(), minimapa.getAltura());
        formas.setColor(AMARELO);
        ponto(Missao.PLATAFORMA.x(), Missao.PLATAFORMA.y(), c * 0.45f);
        for (Passageiro p : missao.getPassageiros()) {
            formas.setColor(corMinimapa(p.getTipo()));
            ponto(p.getPosicao().x(), p.getPosicao().y(), c * 0.32f);
        }
        formas.setColor(0.6f, 0.58f, 0.56f, 1f);
        for (Asteroide a : missao.getAsteroides()) {
            ponto(a.getPosicao().x(), a.getPosicao().y(), c * 0.3f);
        }
        formas.setColor(partida.getDificuldade().inimigosCacam() ? MINI_CACADOR : VERMELHO);
        for (Inimigo i : missao.getInimigos()) {
            Interpolador v = visualDe(i);
            ponto(v.getX(), v.getY(), c * 0.32f);
        }
        formas.setColor(Color.WHITE);
        ponto(naveVisual.getX(), naveVisual.getY(), c * 0.38f);
        formas.end();
        formas.begin(ShapeType.Line);
        formas.setColor(1f, 0.82f, 0.25f, 0.8f);
        formas.rect(minimapa.getOrigemX(), minimapa.getOrigemY(), minimapa.getLargura(), minimapa.getAltura());
        formas.end();
    }

    private void ponto(float mapaX, float mapaY, float raio) {
        float c = minimapa.getCelula();
        formas.circle(minimapa.telaX(mapaX) + c / 2, minimapa.telaY(mapaY) + c / 2, raio, 12);
    }

    private static Color corMinimapa(TipoPassageiro tipo) {
        return switch (tipo) {
            case PROFESSOR -> MINI_PROFESSOR;
            case ENGENHEIRO -> MINI_ENGENHEIRO;
            case ASTRONAUTA -> Color.WHITE;
        };
    }

    private void desenharFaixaFinal() {
        boolean vitoria = partida.getEstado() == EstadoPartida.VITORIA;
        textoCentralizado(recursos.fonteTitulo(), vitoria ? "MISSÃO CUMPRIDA!" : "FIM DE JOGO", 400, vitoria ? VERDE : VERMELHO);
    }

    @Override
    public void dispose() {
        modelBatch.dispose();
        modelos.dispose();
    }
}
