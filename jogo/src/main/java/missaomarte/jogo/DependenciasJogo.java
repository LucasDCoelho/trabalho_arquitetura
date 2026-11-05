package missaomarte.jogo;

import java.time.Clock;
import java.util.function.Supplier;
import missaomarte.aplicacao.CriadorMissao;
import missaomarte.aplicacao.RankingRepository;
import missaomarte.dominio.MovimentoInimigo;

/**
 * O que cada plataforma injeta no jogo. O launcher (desktop, Android) decide as implementações;
 * o módulo {@code jogo} só conhece as interfaces do {@code core}.
 *
 * @param ranking criado de forma preguiçosa, depois que o libGDX inicializa (o caminho pode depender da plataforma)
 */
public record DependenciasJogo(
        CriadorMissao criadorMissao,
        MovimentoInimigo movimentoInimigo,
        Clock relogio,
        Supplier<RankingRepository> ranking) {
}
