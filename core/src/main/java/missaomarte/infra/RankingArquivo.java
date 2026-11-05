package missaomarte.infra;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import missaomarte.aplicacao.RankingIndisponivelException;
import missaomarte.aplicacao.RankingRepository;
import missaomarte.aplicacao.RegistroRanking;
import missaomarte.dominio.Dificuldade;

/**
 * Ranking local em arquivo texto, uma linha por vitória:
 * {@code piloto|pontuacao|DIFICULDADE|passageiros|dd/MM/yyyy HH:mm|tempoSegundos}
 * (mesmo formato da versão console SOLID). Linhas corrompidas são ignoradas.
 */
public class RankingArquivo implements RankingRepository {
    static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String SEPARADOR = "|";

    private final Path arquivo;

    public RankingArquivo(Path arquivo) {
        this.arquivo = arquivo;
    }

    @Override
    public void salvar(RegistroRanking r) {
        String linha = String.join(SEPARADOR,
                r.piloto().replace(SEPARADOR, "/"),
                Integer.toString(r.pontuacao()),
                r.dificuldade().name(),
                Integer.toString(r.passageirosResgatados()),
                r.dataHora().format(FORMATO_DATA),
                Long.toString(r.tempoSegundos()));
        try {
            Path pasta = arquivo.toAbsolutePath().getParent();
            if (pasta != null) {
                Files.createDirectories(pasta);
            }
            Files.writeString(arquivo, linha + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new RankingIndisponivelException("Não foi possível salvar o ranking em " + arquivo, e);
        }
    }

    @Override
    public List<RegistroRanking> listar() {
        if (!Files.exists(arquivo)) {
            return List.of();
        }
        List<String> linhas;
        try {
            linhas = Files.readAllLines(arquivo, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RankingIndisponivelException("Não foi possível ler o ranking em " + arquivo, e);
        }
        List<RegistroRanking> registros = new ArrayList<>();
        for (String linha : linhas) {
            converter(linha).ifPresent(registros::add);
        }
        return registros;
    }

    private Optional<RegistroRanking> converter(String linha) {
        String[] p = linha.split("\\|");
        if (p.length < 6) {
            return Optional.empty();
        }
        try {
            return Optional.of(new RegistroRanking(
                    p[0],
                    Integer.parseInt(p[1].trim()),
                    Dificuldade.deTexto(p[2]),
                    Integer.parseInt(p[3].trim()),
                    LocalDateTime.parse(p[4].trim(), FORMATO_DATA),
                    Long.parseLong(p[5].trim())));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    @Override
    public void limpar() {
        try {
            Files.deleteIfExists(arquivo);
        } catch (IOException e) {
            throw new RankingIndisponivelException("Não foi possível limpar o ranking em " + arquivo, e);
        }
    }
}
