package missaomarte.jogo.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import missaomarte.jogo.apresentacao.ControlesToque.Botao;
import missaomarte.jogo.apresentacao.ControlesToque.Retangulo;
import org.junit.jupiter.api.Test;

class ControlesToqueTest {

    private static Botao<String> botao(float x, float y, float largura, float altura, String acao) {
        return new Botao<>(new Retangulo(x, y, largura, altura), acao, acao);
    }

    private final ControlesToque<String> controles = new ControlesToque<>(List.of(
            botao(100, 100, 50, 40, "A"),
            botao(300, 100, 50, 40, "B")));

    @Test
    void pontoDentroDevolveAAcaoDoBotao() {
        assertEquals(Optional.of("A"), controles.acaoEm(120, 110));
        assertEquals(Optional.of("B"), controles.acaoEm(325, 139));
    }

    @Test
    void pontoForaDeTodosNaoDevolveNada() {
        assertTrue(controles.acaoEm(200, 120).isEmpty());
        assertTrue(controles.acaoEm(120, 99.9f).isEmpty());
        assertTrue(controles.acaoEm(150.1f, 120).isEmpty());
    }

    @Test
    void bordaContaComoDentro() {
        assertEquals(Optional.of("A"), controles.acaoEm(100, 100));
        assertEquals(Optional.of("A"), controles.acaoEm(150, 140));
        assertEquals(Optional.of("A"), controles.acaoEm(100, 140));
        assertEquals(Optional.of("A"), controles.acaoEm(150, 120));
    }

    @Test
    void sobrepostosVenceOUltimoDaLista() {
        ControlesToque<String> c = new ControlesToque<>(List.of(
                botao(0, 0, 100, 100, "fundo"),
                botao(50, 50, 100, 100, "frente")));
        assertEquals(Optional.of("frente"), c.acaoEm(75, 75));
        assertEquals(Optional.of("fundo"), c.acaoEm(25, 25));
        assertEquals(Optional.of("frente"), c.acaoEm(125, 125));
        // Encostados pela borda: o ponto da borda comum também é do último.
        ControlesToque<String> encostados = new ControlesToque<>(List.of(
                botao(0, 0, 10, 10, "esquerda"),
                botao(10, 0, 10, 10, "direita")));
        assertEquals(Optional.of("direita"), encostados.acaoEm(10, 5));
    }

    @Test
    void listaVaziaNuncaTemAcao() {
        ControlesToque<String> vazio = new ControlesToque<>(List.of());
        assertTrue(vazio.acaoEm(0, 0).isEmpty());
        assertTrue(vazio.getBotoes().isEmpty());
    }

    @Test
    void listaEhCopiaImutavel() {
        assertThrows(UnsupportedOperationException.class, () -> controles.getBotoes().add(botao(0, 0, 1, 1, "X")));
    }

    @Test
    void sobreposicaoDeRetangulosIgnoraBordaComum() {
        Retangulo a = new Retangulo(0, 0, 10, 10);
        assertTrue(a.sobrepoe(new Retangulo(5, 5, 10, 10)));
        assertFalse(a.sobrepoe(new Retangulo(10, 0, 10, 10)));
        assertFalse(a.sobrepoe(new Retangulo(0, 10, 10, 10)));
        assertTrue(a.sobrepoe(new Retangulo(2, 2, 1, 1)));
        assertTrue(new Retangulo(2, 2, 1, 1).dentroDe(a));
        assertFalse(new Retangulo(5, 5, 10, 10).dentroDe(a));
    }

    @Test
    void tamanhoNegativoEhRecusado() {
        assertThrows(IllegalArgumentException.class, () -> new Retangulo(0, 0, -1, 10));
        assertThrows(IllegalArgumentException.class, () -> new Retangulo(0, 0, 10, -1));
    }
}
