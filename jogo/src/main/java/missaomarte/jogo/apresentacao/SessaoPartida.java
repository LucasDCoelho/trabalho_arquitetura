package missaomarte.jogo.apresentacao;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import missaomarte.aplicacao.RankingIndisponivelException;
import missaomarte.aplicacao.ServicoRanking;
import missaomarte.dominio.partida.Comando;
import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.dominio.partida.Evento;
import missaomarte.dominio.partida.Partida;
import missaomarte.dominio.partida.ResultadoTurno;

/**
 * Presenter da tela de partida: repassa comandos ao motor e guarda o que a tela precisa mostrar
 * (mensagens recentes, sons do turno, flag de colisão). Não desenha nada e não decide regra.
 */
public class SessaoPartida {
    public static final int MAX_MENSAGENS = 4;

    private final Partida partida;
    private final ServicoRanking ranking;
    private final Deque<String> mensagens = new ArrayDeque<>();
    private boolean colidiuNoUltimoTurno;
    private boolean salvaNoRanking;

    public SessaoPartida(Partida partida, ServicoRanking ranking) {
        this.partida = partida;
        this.ranking = ranking;
        adicionarMensagem("Resgate os passageiros e volte à plataforma L.");
    }

    /** Executa o comando e devolve os sons a tocar neste turno. */
    public List<SomJogo> processar(Comando comando) {
        if (partida.getEstado().encerrada()) {
            return List.of();
        }
        ResultadoTurno resultado = partida.executar(comando);
        List<SomJogo> sons = new ArrayList<>();
        colidiuNoUltimoTurno = false;
        for (Evento evento : resultado.eventos()) {
            TradutorEventos.mensagem(evento, resultado, partida.getMissao().getNave().getVidas())
                    .ifPresent(this::adicionarMensagem);
            TradutorEventos.som(evento).ifPresent(sons::add);
            if (evento == Evento.COLISAO || evento == Evento.NAVE_DESTRUIDA) {
                colidiuNoUltimoTurno = true;
            }
        }
        if (partida.getEstado() == EstadoPartida.VITORIA) {
            registrarNoRanking();
        }
        return sons;
    }

    private void registrarNoRanking() {
        try {
            salvaNoRanking = ranking.registrar(partida.resumo()).isPresent();
        } catch (RankingIndisponivelException e) {
            adicionarMensagem("Aviso: não foi possível salvar no ranking.");
        }
    }

    private void adicionarMensagem(String texto) {
        mensagens.addFirst(texto);
        while (mensagens.size() > MAX_MENSAGENS) {
            mensagens.removeLast();
        }
    }

    /** Mais recente primeiro. */
    public List<String> getMensagens() {
        return List.copyOf(mensagens);
    }

    public boolean colidiuNoUltimoTurno() {
        return colidiuNoUltimoTurno;
    }

    public boolean encerrada() {
        return partida.getEstado().encerrada();
    }

    public boolean salvaNoRanking() {
        return salvaNoRanking;
    }

    public Partida getPartida() {
        return partida;
    }
}
