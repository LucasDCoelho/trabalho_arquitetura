package missaomarte.servidor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class UrlBancoDadosTest {

    @Test
    void urlDoRenderSemPortaViraJdbcSemCredenciais() {
        assertEquals(Optional.of("jdbc:postgresql://dpg-abc123-a/missaomarte"),
                UrlBancoDados.paraJdbc("postgresql://missaomarte:s3nh4@dpg-abc123-a/missaomarte"));
    }

    @Test
    void prefixoPostgresComPortaEQueryPreservaPortaEQuery() {
        assertEquals(Optional.of("jdbc:postgresql://host.exemplo.com:6543/db?sslmode=require"),
                UrlBancoDados.paraJdbc("postgres://u:p@host.exemplo.com:6543/db?sslmode=require"));
    }

    @Test
    void urlJdbcVaziaOuAusenteNaoEhTocada() {
        assertTrue(UrlBancoDados.paraJdbc("jdbc:postgresql://banco:5432/missaomarte").isEmpty());
        assertTrue(UrlBancoDados.paraJdbc("   ").isEmpty());
        assertTrue(UrlBancoDados.paraJdbc(null).isEmpty());
    }

    @Test
    void urlSemNomeDoBancoEhRejeitada() {
        assertThrows(IllegalArgumentException.class, () -> UrlBancoDados.paraJdbc("postgresql://u:p@host/"));
    }
}
