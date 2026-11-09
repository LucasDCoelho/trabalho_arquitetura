package missaomarte.jogo.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import missaomarte.jogo.rede.ApiException;
import org.junit.jupiter.api.Test;

class EstadoContaTest {

    private static void digitar(EstadoConta c, String texto) {
        for (char x : texto.toCharArray()) {
            c.digitar(x);
        }
    }

    private static EstadoConta preenchido(String nome, String senha) {
        EstadoConta c = new EstadoConta();
        digitar(c, nome);
        c.alternarCampo();
        digitar(c, senha);
        return c;
    }

    @Test
    void comecaEntrandoPeloCampoNome() {
        EstadoConta c = new EstadoConta();
        assertEquals(EstadoConta.Modo.ENTRAR, c.getModo());
        assertEquals(EstadoConta.Campo.NOME, c.getCampo());
    }

    @Test
    void nomeIgnoraControleESegueRegrasDoMenu() {
        EstadoConta c = new EstadoConta();
        digitar(c, " A\tn\ra\b\n|\u007f ");
        assertEquals("Ana ", c.getNome());
        digitar(c, "x".repeat(30));
        assertEquals(16, c.getNome().length());
    }

    @Test
    void senhaAceitaSimbolosMasNaoControle() {
        EstadoConta c = new EstadoConta();
        c.alternarCampo();
        digitar(c, "a b|\t\r\b\n\u007f\"");
        assertEquals("*****", c.getSenhaMascarada());
        assertEquals("", c.getNome());
    }

    @Test
    void senhaLimitadaA72Caracteres() {
        EstadoConta c = new EstadoConta();
        c.alternarCampo();
        digitar(c, "x".repeat(100));
        assertEquals(72, c.getSenhaMascarada().length());
    }

    @Test
    void senhaNuncaPassaDe72BytesEmUtf8() {
        EstadoConta c = preenchido("Ana", "ç".repeat(100));
        assertEquals(36, c.getSenhaMascarada().length());
        String enviada = c.prepararEnvio().orElseThrow().senha();
        assertTrue(enviada.getBytes(StandardCharsets.UTF_8).length <= 72);
    }

    @Test
    void mascaraSoUsaAsteriscos() {
        EstadoConta c = preenchido("Ana", "segredo");
        assertEquals("*******", c.getSenhaMascarada());
        assertFalse(c.getSenhaMascarada().contains("s"));
    }

    @Test
    void apagarAgeNoCampoAtivo() {
        EstadoConta c = preenchido("Ana", "abc");
        c.apagar();
        assertEquals("**", c.getSenhaMascarada());
        assertEquals("Ana", c.getNome());
        c.alternarCampo();
        c.apagar();
        assertEquals("An", c.getNome());
    }

    @Test
    void apagarVazioNaoFalha() {
        new EstadoConta().apagar();
    }

    @Test
    void alternarModoLimpaErro() {
        EstadoConta c = new EstadoConta();
        c.prepararEnvio();
        assertFalse(c.getErro().isEmpty());
        c.alternarModo();
        assertEquals(EstadoConta.Modo.CADASTRAR, c.getModo());
        assertEquals("", c.getErro());
        c.alternarModo();
        assertEquals(EstadoConta.Modo.ENTRAR, c.getModo());
    }

    @Test
    void validaNomeLocalmente() {
        for (String nome : new String[] { "", "Ab", "-Ana", ".Ana", "A " }) {
            EstadoConta c = preenchido(nome, "segredo123");
            assertTrue(c.prepararEnvio().isEmpty(), nome);
            assertFalse(c.getErro().isEmpty(), nome);
            assertFalse(c.isOcupado());
            assertEquals(10, c.getSenhaMascarada().length(), "senha fica até o envio de verdade");
        }
    }

    @Test
    void validaSenhaLocalmente() {
        EstadoConta c = preenchido("Ana", "1234567");
        assertTrue(c.prepararEnvio().isEmpty());
        assertTrue(c.getErro().contains("senha"));
    }

    @Test
    void cadastroRecusaSenhaSoDeEspacosSemEnviar() {
        EstadoConta c = preenchido("Ana", " ".repeat(10));
        c.alternarModo();

        assertTrue(c.prepararEnvio().isEmpty());

        assertEquals("A senha não pode ser só de espaços.", c.getErro());
        assertFalse(c.isOcupado());
        assertEquals(10, c.getSenhaMascarada().length());
    }

    @Test
    void cadastroComPoucosEspacosDaOMesmoErroESenhaVaziaFalaDoTamanho() {
        EstadoConta curta = preenchido("Ana", "   ");
        curta.alternarModo();
        assertTrue(curta.prepararEnvio().isEmpty());
        assertEquals("A senha não pode ser só de espaços.", curta.getErro());

        EstadoConta vazia = preenchido("Ana", "");
        vazia.alternarModo();
        assertTrue(vazia.prepararEnvio().isEmpty());
        assertEquals("A senha precisa de pelo menos 8 caracteres.", vazia.getErro());
    }

    @Test
    void cadastroAceitaSenhaComEspacosEOutrosCaracteres() {
        EstadoConta c = preenchido("Ana", "    a    ");
        c.alternarModo();
        assertEquals("    a    ", c.prepararEnvio().orElseThrow().senha());
    }

    @Test
    void entrarNaoBarraSenhaSoDeEspacosLocalmente() {
        EstadoConta c = preenchido("Ana", " ".repeat(10));
        assertEquals(" ".repeat(10), c.prepararEnvio().orElseThrow().senha());
    }

    @Test
    void envioTiraEspacosDoNomeEPreservaOModo() {
        EstadoConta c = preenchido("Ana Silva ", "12345678");
        c.alternarModo();
        EstadoConta.Envio envio = c.prepararEnvio().orElseThrow();
        assertEquals("Ana Silva", envio.nome());
        assertEquals("12345678", envio.senha());
        assertEquals(EstadoConta.Modo.CADASTRAR, envio.modo());
    }

    @Test
    void envioLimpaASenhaEMarcaOcupado() {
        EstadoConta c = preenchido("Ana", "segredo123");
        c.prepararEnvio();
        assertTrue(c.isOcupado());
        assertEquals("", c.getSenhaMascarada());
    }

    @Test
    void ocupadoImpedeEnvioDuploEEdicao() {
        EstadoConta c = preenchido("Ana", "segredo123");
        assertTrue(c.prepararEnvio().isPresent());

        assertTrue(c.prepararEnvio().isEmpty());
        c.digitar('x');
        c.apagar();
        c.alternarModo();
        c.alternarCampo();

        assertEquals("", c.getSenhaMascarada());
        assertEquals("Ana", c.getNome());
        assertEquals(EstadoConta.Modo.ENTRAR, c.getModo());
        assertEquals(EstadoConta.Campo.SENHA, c.getCampo());
    }

    @Test
    void toqueSelecionaOCampoDiretamente() {
        EstadoConta c = new EstadoConta();
        c.selecionarCampo(EstadoConta.Campo.SENHA);
        assertEquals(EstadoConta.Campo.SENHA, c.getCampo());
        c.selecionarCampo(EstadoConta.Campo.SENHA);
        assertEquals(EstadoConta.Campo.SENHA, c.getCampo(), "tocar no campo atual não alterna");
        c.selecionarCampo(EstadoConta.Campo.NOME);
        assertEquals(EstadoConta.Campo.NOME, c.getCampo());
    }

    @Test
    void ocupadoImpedeSelecionarCampo() {
        EstadoConta c = preenchido("Ana", "segredo123");
        c.prepararEnvio();
        c.selecionarCampo(EstadoConta.Campo.NOME);
        assertEquals(EstadoConta.Campo.SENHA, c.getCampo());
    }

    @Test
    void falhaLiberaMostraErroEVoltaParaASenha() {
        EstadoConta c = preenchido("Ana", "segredo123");
        c.prepararEnvio();
        c.alternarCampo();

        c.falha(new ApiException(ApiException.Tipo.RECUSADO, "Nome ou senha incorretos."));

        assertFalse(c.isOcupado());
        assertFalse(c.isConcluido());
        assertEquals("Nome ou senha incorretos.", c.getErro());
        assertEquals(EstadoConta.Campo.SENHA, c.getCampo());
        assertTrue(c.prepararEnvio().isEmpty(), "a senha foi limpa: precisa digitar de novo");
    }

    @Test
    void erroDoServidorViraTextoQueAFonteMostra() {
        EstadoConta c = new EstadoConta();
        c.falha(new ApiException(ApiException.Tipo.RECUSADO, "Nome — inválido\n" + "x".repeat(300)));
        assertTrue(c.getErro().startsWith("Nome ? inválido x"));
        assertEquals(160, c.getErro().length());
    }

    @Test
    void sucessoConclui() {
        EstadoConta c = preenchido("Ana", "segredo123");
        c.prepararEnvio();
        c.sucesso("Ana");
        assertTrue(c.isConcluido());
        assertFalse(c.isOcupado());
    }

    @Test
    void envioNaoExpoeSenhaNoToString() {
        EstadoConta.Envio envio = preenchido("Ana", "segredo123").prepararEnvio().orElseThrow();
        assertFalse(envio.toString().contains("segredo123"));
    }
}
