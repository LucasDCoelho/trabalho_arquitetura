package missaomarte.jogo.apresentacao;

import java.util.Optional;
import missaomarte.dominio.Passageiro;
import missaomarte.dominio.partida.Evento;
import missaomarte.dominio.partida.ResultadoTurno;

/** Evento do domínio → texto e som. É aqui que a interface decide como "contar" o que aconteceu. */
public final class TradutorEventos {
    private TradutorEventos() {
    }

    public static Optional<String> mensagem(Evento evento, ResultadoTurno resultado, int vidasRestantes) {
        return Optional.ofNullable(switch (evento) {
            case PASSAGEIRO_EMBARCOU -> {
                Passageiro p = resultado.passageiroEmbarcado().orElseThrow();
                yield String.format("%s embarcou! +%d pontos", p.getNome(), p.getPontuacao());
            }
            case NENHUM_PASSAGEIRO_AQUI -> "Nenhum passageiro nesta posição.";
            case NAVE_CHEIA -> "Nave cheia!";
            case NAVE_BLOQUEADA_NA_BORDA -> "Limite do mapa.";
            case COLISAO -> "Colisão! Vidas restantes: " + vidasRestantes;
            case NAVE_DESTRUIDA -> "GAME OVER! A nave foi destruída.";
            case SEM_COMBUSTIVEL -> "Combustível esgotado! Missão perdida.";
            case TODOS_RESGATADOS_RETORNE -> "Todos a bordo! Volte à plataforma L em (0,0).";
            case MISSAO_CUMPRIDA -> "Missão cumprida!";
            case MISSAO_ABORTADA -> "Missão abortada.";
            case NAVE_MOVEU -> null;
        });
    }

    public static Optional<SomJogo> som(Evento evento) {
        return Optional.ofNullable(switch (evento) {
            case NAVE_MOVEU -> SomJogo.PASSO;
            case NAVE_BLOQUEADA_NA_BORDA, NENHUM_PASSAGEIRO_AQUI, NAVE_CHEIA -> SomJogo.BLOQUEIO;
            case PASSAGEIRO_EMBARCOU -> SomJogo.EMBARQUE;
            case COLISAO -> SomJogo.COLISAO;
            case MISSAO_CUMPRIDA -> SomJogo.VITORIA;
            case NAVE_DESTRUIDA, SEM_COMBUSTIVEL -> SomJogo.DERROTA;
            case TODOS_RESGATADOS_RETORNE, MISSAO_ABORTADA -> null;
        });
    }
}
