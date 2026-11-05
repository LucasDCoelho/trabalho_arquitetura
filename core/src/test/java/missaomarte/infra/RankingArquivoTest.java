package missaomarte.infra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import missaomarte.aplicacao.RegistroRanking;
import missaomarte.dominio.Dificuldade;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RankingArquivoTest {
    @TempDir
    Path pasta;

    private static RegistroRanking registro(String piloto, int pontos) {
        return new RegistroRanking(piloto, pontos, Dificuldade.DIFICIL, 6,
                LocalDateTime.of(2026, 11, 4, 21, 15), 87);
    }

    @Test
    void arquivoInexistenteEhRankingVazio() {
        assertTrue(new RankingArquivo(pasta.resolve("nao-existe.txt")).listar().isEmpty());
    }

    @Test
    void salvaELeDeVolta() {
        RankingArquivo repo = new RankingArquivo(pasta.resolve("sub/ranking.txt"));
        repo.salvar(registro("Lucas", 33));
        repo.salvar(registro("João", 12));

        List<RegistroRanking> lidos = repo.listar();

        assertEquals(List.of(registro("Lucas", 33), registro("João", 12)), lidos);
    }

    @Test
    void leFormatoDaVersaoSolidEIgnoraLinhasCorrompidas() throws IOException {
        Path arquivo = pasta.resolve("ranking.txt");
        Files.write(arquivo, List.of(
                "Ana|25|FACIL|4|03/11/2026 10:00|40",
                "linha quebrada",
                "Bia|abc|MEDIO|5|03/11/2026 10:00|40"), StandardCharsets.UTF_8);

        List<RegistroRanking> lidos = new RankingArquivo(arquivo).listar();

        assertEquals(1, lidos.size());
        assertEquals("Ana", lidos.get(0).piloto());
        assertEquals(Dificuldade.FACIL, lidos.get(0).dificuldade());
    }

    @Test
    void separadorNoNomeNaoQuebraOArquivo() {
        RankingArquivo repo = new RankingArquivo(pasta.resolve("r.txt"));
        repo.salvar(registro("A|B", 10));
        assertEquals("A/B", repo.listar().get(0).piloto());
    }

    @Test
    void limparApagaOArquivo() {
        Path arquivo = pasta.resolve("r.txt");
        RankingArquivo repo = new RankingArquivo(arquivo);
        repo.salvar(registro("A", 1));
        repo.limpar();
        assertFalse(Files.exists(arquivo));
        assertTrue(repo.listar().isEmpty());
    }
}
