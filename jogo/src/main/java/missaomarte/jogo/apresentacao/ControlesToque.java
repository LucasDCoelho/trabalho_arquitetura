package missaomarte.jogo.apresentacao;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Botões de toque de uma tela, em coordenadas do mundo (1280x720). Não desenha nada: a tela desenha
 * os botões e repassa cada toque, já convertido para o mundo, a {@link #acaoEm}.
 *
 * <p>Regras do toque: a borda do botão conta como dentro; se dois botões se sobrepõem, vence o
 * último da lista, que é também o desenhado por cima. Os layouts das telas não se sobrepõem.
 *
 * @param <A> o que a tela faz quando o botão é tocado (em geral um enum da tela)
 */
public final class ControlesToque<A> {

    /** Retângulo pelo canto inferior esquerdo, como o libGDX desenha. */
    public record Retangulo(float x, float y, float largura, float altura) {
        public Retangulo {
            if (largura < 0 || altura < 0) {
                throw new IllegalArgumentException("Largura e altura não podem ser negativas.");
            }
        }

        public float direita() {
            return x + largura;
        }

        public float topo() {
            return y + altura;
        }

        /** Inclui a borda. */
        public boolean contem(float px, float py) {
            return px >= x && px <= direita() && py >= y && py <= topo();
        }

        /** Áreas que só encostam na borda não contam como sobrepostas. */
        public boolean sobrepoe(Retangulo outro) {
            return x < outro.direita() && outro.x < direita() && y < outro.topo() && outro.y < topo();
        }

        public boolean dentroDe(Retangulo externo) {
            return x >= externo.x && y >= externo.y && direita() <= externo.direita() && topo() <= externo.topo();
        }
    }

    /** Rótulo vazio = só a moldura (usado em campos de texto, cujo conteúdo a tela já escreve). */
    public record Botao<A>(Retangulo area, String rotulo, A acao) {
        public Botao {
            Objects.requireNonNull(area, "area");
            Objects.requireNonNull(rotulo, "rotulo");
            Objects.requireNonNull(acao, "acao");
        }
    }

    private final List<Botao<A>> botoes;

    public ControlesToque(List<Botao<A>> botoes) {
        this.botoes = List.copyOf(botoes);
    }

    /** Ação do botão no ponto; vazio se o toque não caiu em nenhum. */
    public Optional<A> acaoEm(float x, float y) {
        for (int i = botoes.size() - 1; i >= 0; i--) {
            Botao<A> botao = botoes.get(i);
            if (botao.area().contem(x, y)) {
                return Optional.of(botao.acao());
            }
        }
        return Optional.empty();
    }

    /** Na ordem de desenho. */
    public List<Botao<A>> getBotoes() {
        return botoes;
    }
}
