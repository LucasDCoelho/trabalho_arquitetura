package missaomarte.jogo;

import java.time.Clock;
import java.util.function.Supplier;
import missaomarte.aplicacao.CriadorMissao;
import missaomarte.aplicacao.EscolhaMovimento;
import missaomarte.aplicacao.RankingRepository;
import missaomarte.jogo.rede.ClienteApi;

/**
 * O que cada plataforma injeta no jogo. O launcher (desktop, Android) decide as implementações;
 * o módulo {@code jogo} só conhece as interfaces do {@code core}.
 *
 * @param ranking criado de forma preguiçosa, depois que o libGDX inicializa (o caminho pode depender da plataforma)
 * @param clienteApi acesso ao servidor do ranking online
 * @param controlesNaTela desenha botões de toque (Android); no desktop o teclado basta
 */
public record DependenciasJogo(
        CriadorMissao criadorMissao,
        EscolhaMovimento movimentos,
        Clock relogio,
        Supplier<RankingRepository> ranking,
        ClienteApi clienteApi,
        boolean controlesNaTela) {
}
