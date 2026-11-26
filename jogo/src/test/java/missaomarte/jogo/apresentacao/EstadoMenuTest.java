package missaomarte.jogo.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import missaomarte.dominio.Dificuldade;
import org.junit.jupiter.api.Test;

class EstadoMenuTest {

    @Test
    void nomeVazioViraPilotoAnonimo() {
        assertEquals("Piloto Anônimo", new EstadoMenu().nomeDoPiloto());
    }

    @Test
    void comContaOPilotoEhAContaSemElaONomeDigitado() {
        EstadoMenu m = new EstadoMenu();
        m.digitar('Z');
        assertEquals("Conta", m.pilotoDaPartida("Conta"));
        assertEquals("Z", m.pilotoDaPartida(null));
    }

    @Test
    void digitaApagaEFiltraCaracteres() {
        EstadoMenu m = new EstadoMenu();
        for (char c : " Ana\r\b|".toCharArray()) {
            m.digitar(c);
        }
        assertEquals("Ana", m.getNomeDigitado());
        m.apagar();
        assertEquals("An", m.getNomeDigitado());
    }

    @Test
    void nomeTemLimite() {
        EstadoMenu m = new EstadoMenu();
        for (int i = 0; i < 30; i++) {
            m.digitar('x');
        }
        assertEquals(EstadoMenu.TAMANHO_MAX_NOME, m.getNomeDigitado().length());
    }

    @Test
    void dificuldadeCircula() {
        EstadoMenu m = new EstadoMenu();
        m.proximaDificuldade();
        assertEquals(Dificuldade.DIFICIL, m.getDificuldade());
        m.proximaDificuldade();
        assertEquals(Dificuldade.INSANO, m.getDificuldade());
        m.proximaDificuldade();
        assertEquals(Dificuldade.FACIL, m.getDificuldade());
        m.dificuldadeAnterior();
        assertEquals(Dificuldade.INSANO, m.getDificuldade());
        m.dificuldadeAnterior();
        assertEquals(Dificuldade.DIFICIL, m.getDificuldade());
    }

    @Test
    void tamanhoRespeitaMinimoDaDificuldadeEMaximo() {
        EstadoMenu m = new EstadoMenu();
        m.proximaDificuldade(); // DIFÍCIL: mínimo 2
        for (int i = 0; i < 10; i++) {
            m.diminuirMapa();
        }
        assertEquals(2, m.getRaio());
        for (int i = 0; i < 20; i++) {
            m.aumentarMapa();
        }
        assertEquals(EstadoMenu.RAIO_MAXIMO, m.getRaio());
    }

    @Test
    void visaoComecaNo2DEAlterna() {
        EstadoMenu menu = new EstadoMenu();
        assertEquals(ModoVisao.CLASSICA_2D, menu.getVisao());
        menu.alternarVisao();
        assertEquals(ModoVisao.ORBITA_3D, menu.getVisao());
        menu.alternarVisao();
        assertEquals(ModoVisao.CLASSICA_2D, menu.getVisao());
    }
}
