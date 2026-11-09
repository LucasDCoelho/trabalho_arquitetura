package missaomarte.aplicacao;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Random;
import missaomarte.dominio.Dificuldade;
import missaomarte.dominio.Inimigo;
import missaomarte.dominio.Limites;
import missaomarte.dominio.Missao;
import missaomarte.dominio.Nave;
import missaomarte.dominio.Posicao;
import missaomarte.dominio.Professor;
import missaomarte.dominio.partida.Comando;
import missaomarte.dominio.partida.EstadoPartida;
import missaomarte.dominio.partida.Evento;
import missaomarte.dominio.partida.Partida;
import missaomarte.dominio.partida.ResultadoTurno;
import org.junit.jupiter.api.Test;

/** Perseguição determinística: Random com semente fixa ou com respostas controladas. */
class MovimentoCacadorTest {
    private static final int RAIO = 4;

    private static int[] passo(MovimentoCacador cacador, Posicao inimigo, Posicao nave) {
        return cacador.proximoPasso(new Inimigo(inimigo), nave);
    }

    @Test
    void persegueNoEixoXQuandoDistanciaHorizontalEMaior() {
        MovimentoCacador cacador = new MovimentoCacador(new RandomFixo(true), RAIO);

        assertArrayEquals(new int[] { -1, 0 }, passo(cacador, new Posicao(3, 1), Posicao.ORIGEM));
        assertArrayEquals(new int[] { 1, 0 }, passo(cacador, new Posicao(-2, 0), Posicao.ORIGEM));
    }

    @Test
    void persegueNoEixoYQuandoDistanciaVerticalEMaior() {
        MovimentoCacador cacador = new MovimentoCacador(new RandomFixo(true), RAIO);

        assertArrayEquals(new int[] { 0, -1 }, passo(cacador, new Posicao(1, 3), Posicao.ORIGEM));
        assertArrayEquals(new int[] { 0, 1 }, passo(cacador, new Posicao(0, -2), Posicao.ORIGEM));
    }

    @Test
    void empateEntreEixosUsaORandom() {
        RandomFixo escolheX = new RandomFixo(true);
        RandomFixo escolheY = new RandomFixo(false);

        assertArrayEquals(new int[] { -1, 0 },
                passo(new MovimentoCacador(escolheX, RAIO), new Posicao(2, 2), Posicao.ORIGEM));
        assertArrayEquals(new int[] { 0, -1 },
                passo(new MovimentoCacador(escolheY, RAIO), new Posicao(2, 2), Posicao.ORIGEM));
        assertEquals(1, escolheX.chamadasNextBoolean);
        assertEquals(1, escolheY.chamadasNextBoolean);
    }

    @Test
    void dentroDoRaioNuncaAndaNaDiagonal() {
        MovimentoCacador cacador = new MovimentoCacador(new Random(42), RAIO);
        for (int x = -RAIO; x <= RAIO; x++) {
            for (int y = -RAIO; y <= RAIO; y++) {
                int distancia = Math.abs(x) + Math.abs(y);
                if (distancia == 0 || distancia > RAIO) {
                    continue;
                }
                for (int repeticao = 0; repeticao < 5; repeticao++) {
                    int[] p = passo(cacador, new Posicao(x, y), Posicao.ORIGEM);
                    assertEquals(1, Math.abs(p[0]) + Math.abs(p[1]),
                            "passo deve ser ortogonal e unitário a partir de (" + x + "," + y + ")");
                    int novaDistancia = Math.abs(x + p[0]) + Math.abs(y + p[1]);
                    assertEquals(distancia - 1, novaDistancia, "passo deve aproximar da nave");
                }
            }
        }
    }

    @Test
    void naMesmaCelulaFicaParado() {
        RandomFixo random = new RandomFixo(true);
        MovimentoCacador cacador = new MovimentoCacador(random, RAIO);

        assertArrayEquals(new int[] { 0, 0 }, passo(cacador, new Posicao(2, -1), new Posicao(2, -1)));
        assertEquals(0, random.chamadasNextBoolean);
        assertEquals(0, random.chamadasNextInt);
    }

    @Test
    void foraDoRaioRepeteOPassoAleatorio() {
        MovimentoCacador cacador = new MovimentoCacador(new Random(7), RAIO);
        MovimentoAleatorio aleatorio = new MovimentoAleatorio(new Random(7));
        Inimigo longe = new Inimigo(new Posicao(5, 5));

        for (int i = 0; i < 50; i++) {
            assertArrayEquals(aleatorio.proximoPasso(longe, Posicao.ORIGEM),
                    cacador.proximoPasso(longe, Posicao.ORIGEM));
        }
    }

    @Test
    void raioZeroSoDetectaNaMesmaCelula() {
        MovimentoCacador cacador = new MovimentoCacador(new Random(3), 0);
        MovimentoAleatorio aleatorio = new MovimentoAleatorio(new Random(3));
        Inimigo vizinho = new Inimigo(new Posicao(1, 0));

        assertArrayEquals(aleatorio.proximoPasso(vizinho, Posicao.ORIGEM),
                cacador.proximoPasso(vizinho, Posicao.ORIGEM));
    }

    @Test
    void raioNegativoLancaExcecao() {
        assertThrows(IllegalArgumentException.class, () -> new MovimentoCacador(new Random(1), -1));
    }

    @Test
    void inimigoATresCelulasAlcancaANaveParadaEColide() {
        Missao missao = new Missao(Limites.centrado(5), new Nave("A-1", Posicao.ORIGEM, 2));
        missao.adicionarPassageiro(new Professor("P", new Posicao(5, 5)));
        Inimigo inimigo = new Inimigo(new Posicao(3, 0));
        missao.adicionarInimigo(inimigo);
        Clock relogio = Clock.fixed(Instant.parse("2026-11-09T12:00:00Z"), ZoneOffset.UTC);
        Partida partida = new Partida("Ana", Dificuldade.INSANO, missao,
                new MovimentoCacador(new Random(11), RAIO), relogio);

        // EMBARCAR sem passageiro: a nave fica parada e não gasta combustível.
        ResultadoTurno primeiro = partida.executar(Comando.EMBARCAR);
        assertEquals(new Posicao(2, 0), inimigo.getPosicao());
        assertFalse(primeiro.teve(Evento.COLISAO));

        partida.executar(Comando.EMBARCAR);
        assertEquals(new Posicao(1, 0), inimigo.getPosicao());

        ResultadoTurno terceiro = partida.executar(Comando.EMBARCAR);
        assertEquals(Posicao.ORIGEM, inimigo.getPosicao());
        assertTrue(terceiro.teve(Evento.COLISAO));
        assertEquals(Nave.VIDAS_INICIAIS - 1, missao.getNave().getVidas());
        assertEquals(EstadoPartida.EM_ANDAMENTO, partida.getEstado());
    }

    /** Random com respostas fixas, para controlar o desempate entre eixos. */
    private static final class RandomFixo extends Random {
        private final boolean booleano;
        int chamadasNextBoolean;
        int chamadasNextInt;

        RandomFixo(boolean booleano) {
            this.booleano = booleano;
        }

        @Override
        public boolean nextBoolean() {
            chamadasNextBoolean++;
            return booleano;
        }

        @Override
        public int nextInt(int limite) {
            chamadasNextInt++;
            return 0;
        }
    }
}
