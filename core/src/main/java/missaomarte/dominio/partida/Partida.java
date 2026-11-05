package missaomarte.dominio.partida;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.Direcao;
import missaomarte.dominio.Missao;
import missaomarte.dominio.MovimentoInimigo;
import missaomarte.dominio.Nave;
import missaomarte.dominio.Passageiro;

/**
 * Motor de uma partida. Contém TODAS as regras de turno, pontuação, vitória e derrota.
 * Não lê teclado, não imprime nada e não sabe se está no console, no libGDX ou no Android.
 *
 * <p>Ordem de um turno (igual à versão console original):
 * <ol>
 *   <li>aplica o comando (mover custa 1 ponto; embarcar soma os pontos do passageiro);</li>
 *   <li>inimigos se movem;</li>
 *   <li>colisão tira uma vida (zero vidas = derrota);</li>
 *   <li>pontuação &lt;= 0 = derrota;</li>
 *   <li>todos resgatados + nave na plataforma (0,0) = vitória.</li>
 * </ol>
 */
public class Partida {
    public static final int CUSTO_MOVIMENTO = 1;

    private final String piloto;
    private final Dificuldade dificuldade;
    private final Missao missao;
    private final MovimentoInimigo movimentoInimigo;
    private final Clock relogio;
    private final Instant inicio;

    private int pontuacao;
    private int movimentos;
    private EstadoPartida estado = EstadoPartida.EM_ANDAMENTO;
    private Instant fim;

    public Partida(String piloto, Dificuldade dificuldade, Missao missao,
                   MovimentoInimigo movimentoInimigo, Clock relogio) {
        this.piloto = Objects.requireNonNull(piloto);
        this.dificuldade = Objects.requireNonNull(dificuldade);
        this.missao = Objects.requireNonNull(missao);
        this.movimentoInimigo = Objects.requireNonNull(movimentoInimigo);
        this.relogio = Objects.requireNonNull(relogio);
        this.inicio = relogio.instant();
        this.pontuacao = dificuldade.pontuacaoInicial();
    }

    public ResultadoTurno executar(Comando comando) {
        Objects.requireNonNull(comando);
        if (estado.encerrada()) {
            throw new IllegalStateException("A partida já terminou: " + estado);
        }
        List<Evento> eventos = new ArrayList<>();

        if (comando == Comando.ABORTAR) {
            eventos.add(Evento.MISSAO_ABORTADA);
            encerrar(EstadoPartida.ABORTADA);
            return new ResultadoTurno(eventos, null, estado);
        }

        Passageiro embarcado = null;
        Optional<Direcao> direcao = comando.direcao();
        if (direcao.isPresent()) {
            boolean moveu = missao.getNave().mover(direcao.get(), missao.getLimites());
            eventos.add(moveu ? Evento.NAVE_MOVEU : Evento.NAVE_BLOQUEADA_NA_BORDA);
            pontuacao -= CUSTO_MOVIMENTO;
            movimentos++;
        } else {
            embarcado = tentarEmbarcar(eventos);
        }

        missao.moverInimigos(movimentoInimigo);
        verificarColisao(eventos);
        verificarCombustivel(eventos);
        verificarVitoria(eventos);

        return new ResultadoTurno(eventos, embarcado, estado);
    }

    private Passageiro tentarEmbarcar(List<Evento> eventos) {
        Optional<Passageiro> alvo = missao.passageiroNaPosicaoDaNave();
        if (alvo.isEmpty()) {
            eventos.add(Evento.NENHUM_PASSAGEIRO_AQUI);
            return null;
        }
        if (!missao.embarcar(alvo.get())) {
            eventos.add(Evento.NAVE_CHEIA);
            return null;
        }
        pontuacao += alvo.get().getPontuacao();
        eventos.add(Evento.PASSAGEIRO_EMBARCOU);
        return alvo.get();
    }

    private void verificarColisao(List<Evento> eventos) {
        if (!missao.naveColidiu()) {
            return;
        }
        Nave nave = missao.getNave();
        nave.perderVida();
        if (nave.destruida()) {
            eventos.add(Evento.NAVE_DESTRUIDA);
            encerrar(EstadoPartida.DERROTA_NAVE_DESTRUIDA);
        } else {
            eventos.add(Evento.COLISAO);
        }
    }

    private void verificarCombustivel(List<Evento> eventos) {
        if (estado.encerrada() || pontuacao > 0) {
            return;
        }
        eventos.add(Evento.SEM_COMBUSTIVEL);
        encerrar(EstadoPartida.DERROTA_SEM_COMBUSTIVEL);
    }

    private void verificarVitoria(List<Evento> eventos) {
        if (estado.encerrada() || !missao.todosResgatados()) {
            return;
        }
        if (missao.naveNaPlataforma()) {
            eventos.add(Evento.MISSAO_CUMPRIDA);
            encerrar(EstadoPartida.VITORIA);
        } else {
            eventos.add(Evento.TODOS_RESGATADOS_RETORNE);
        }
    }

    private void encerrar(EstadoPartida novoEstado) {
        estado = novoEstado;
        fim = relogio.instant();
    }

    public long tempoDecorridoSegundos() {
        Instant referencia = fim != null ? fim : relogio.instant();
        return Duration.between(inicio, referencia).getSeconds();
    }

    public ResumoPartida resumo() {
        return new ResumoPartida(piloto, dificuldade, estado, pontuacao, movimentos,
                missao.getNave().getPassageirosABordo().size(), tempoDecorridoSegundos());
    }

    public String getPiloto() {
        return piloto;
    }

    public Dificuldade getDificuldade() {
        return dificuldade;
    }

    public Missao getMissao() {
        return missao;
    }

    public int getPontuacao() {
        return pontuacao;
    }

    public int getMovimentos() {
        return movimentos;
    }

    public EstadoPartida getEstado() {
        return estado;
    }
}
