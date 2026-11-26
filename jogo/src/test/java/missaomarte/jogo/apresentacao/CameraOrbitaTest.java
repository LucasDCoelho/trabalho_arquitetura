package missaomarte.jogo.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import missaomarte.dominio.Limites;
import missaomarte.jogo.apresentacao.CameraOrbita.Modo;
import missaomarte.jogo.apresentacao.CameraOrbita.Ponto;
import org.junit.jupiter.api.Test;

class CameraOrbitaTest {
    private static final float DELTA = 1e-4f;

    @Test
    void cimaNoMapaEhParaFrenteNoMundo() {
        Ponto p = CameraOrbita.paraMundo(3, 2, 0.5f);
        assertEquals(3f, p.x(), DELTA);
        assertEquals(0.5f, p.y(), DELTA);
        assertEquals(-2f, p.z(), DELTA);
    }

    @Test
    void perseguicaoFicaAtrasEAcimaDaNaveOlhandoParaFrente() {
        CameraOrbita camera = new CameraOrbita(Limites.centrado(5));
        Ponto olho = camera.olho(2, 1);
        Ponto alvo = camera.alvo(2, 1);
        assertEquals(2f, olho.x(), DELTA, "não gira em torno da nave: fica sempre alinhada no X");
        assertTrue(olho.y() > 0, "acima do chão");
        assertTrue(olho.z() > -1f, "atrás da nave (Z maior)");
        assertTrue(alvo.z() < -1f, "olha para a frente da nave");
        assertEquals(0f, alvo.y(), DELTA);
    }

    @Test
    void perseguicaoAcompanhaANave() {
        CameraOrbita camera = new CameraOrbita(Limites.centrado(5));
        Ponto antes = camera.olho(0, 0);
        Ponto depois = camera.olho(1, 3);
        assertEquals(1f, depois.x() - antes.x(), DELTA);
        assertEquals(-3f, depois.z() - antes.z(), DELTA);
    }

    @Test
    void panoramicaCentraNoMapaEIgnoraANave() {
        CameraOrbita camera = new CameraOrbita(new Limites(0, 10, -4, 4));
        camera.alternar();
        camera.atualizar(CameraOrbita.DURACAO_TRANSICAO);
        assertEquals(Modo.PANORAMICA, camera.getModo());
        Ponto alvo = camera.alvo(9, 4);
        assertEquals(5f, alvo.x(), DELTA, "centro do mapa no X");
        assertEquals(camera.olho(0, 0), camera.olho(9, 4));
    }

    @Test
    void panoramicaSobeMaisEmMapaMaior() {
        CameraOrbita pequeno = new CameraOrbita(Limites.centrado(3));
        CameraOrbita grande = new CameraOrbita(Limites.centrado(8));
        pequeno.alternar();
        grande.alternar();
        pequeno.atualizar(1f);
        grande.atualizar(1f);
        assertTrue(grande.olho(0, 0).y() > pequeno.olho(0, 0).y());
    }

    @Test
    void transicaoEhGradualEVolta() {
        CameraOrbita camera = new CameraOrbita(Limites.centrado(5));
        Ponto perseguicao = camera.olho(0, 0);
        camera.alternar();
        camera.atualizar(CameraOrbita.DURACAO_TRANSICAO / 2);
        Ponto meio = camera.olho(0, 0);
        camera.atualizar(CameraOrbita.DURACAO_TRANSICAO);
        Ponto panoramica = camera.olho(0, 0);
        assertTrue(meio.y() > perseguicao.y() && meio.y() < panoramica.y(), "no meio do caminho");

        camera.alternar();
        camera.atualizar(CameraOrbita.DURACAO_TRANSICAO * 2);
        assertEquals(Modo.PERSEGUICAO, camera.getModo());
        assertEquals(perseguicao, camera.olho(0, 0));
    }
}
