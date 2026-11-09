package missaomarte.jogo.rede;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ConfigServidorTest {

    @Test
    void propriedadeTemPrioridade() {
        assertEquals("http://a:1", ConfigServidor.resolver("http://a:1", "http://b:2"));
    }

    @Test
    void ambienteEntraQuandoPropriedadeFaltaOuEstaVazia() {
        assertEquals("http://b:2", ConfigServidor.resolver(null, "http://b:2"));
        assertEquals("http://b:2", ConfigServidor.resolver("", "http://b:2"));
        assertEquals("http://b:2", ConfigServidor.resolver("   ", "http://b:2"));
    }

    @Test
    void semNadaUsaOPadrao() {
        assertEquals("http://localhost:8080", ConfigServidor.resolver(null, null));
        assertEquals("http://localhost:8080", ConfigServidor.resolver("", " "));
        assertEquals("http://localhost:8080", ConfigServidor.resolver("/", null));
    }

    @Test
    void removeBarraFinalEEspacos() {
        assertEquals("http://a:1", ConfigServidor.resolver(" http://a:1/ ", null));
        assertEquals("http://a:1/base", ConfigServidor.resolver("http://a:1/base//", null));
        assertEquals("http://b:2", ConfigServidor.resolver(null, "http://b:2/"));
    }
}
