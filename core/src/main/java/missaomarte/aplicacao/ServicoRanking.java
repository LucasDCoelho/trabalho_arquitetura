package missaomarte.aplicacao;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.dominio.partida.ResumoPartida;

/** Caso de uso do ranking: só vitórias entram; leitura ordenada por pontuação. */
public class ServicoRanking {
    public static final int TAMANHO_TOP = 5;

    private final RankingRepository repositorio;
    private final Clock relogio;

    public ServicoRanking(RankingRepository repositorio, Clock relogio) {
        this.repositorio = repositorio;
        this.relogio = relogio;
    }

    public Optional<RegistroRanking> registrar(ResumoPartida resumo) {
        if (resumo.estado() != EstadoPartida.VITORIA) {
            return Optional.empty();
        }
        RegistroRanking registro = new RegistroRanking(
                resumo.piloto(), resumo.pontuacao(), resumo.dificuldade(),
                resumo.passageirosResgatados(), LocalDateTime.now(relogio), resumo.tempoSegundos());
        repositorio.salvar(registro);
        return Optional.of(registro);
    }

    /** Ordena por pontuação decrescente; empate mantém a ordem de chegada (sort estável). */
    public List<RegistroRanking> top(int n) {
        return repositorio.listar().stream()
                .sorted(Comparator.comparingInt(RegistroRanking::pontuacao).reversed())
                .limit(n)
                .toList();
    }

    public List<RegistroRanking> top() {
        return top(TAMANHO_TOP);
    }

    public void limpar() {
        repositorio.limpar();
    }
}
