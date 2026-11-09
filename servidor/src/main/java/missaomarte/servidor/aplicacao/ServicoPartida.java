package missaomarte.servidor.aplicacao;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import missaomarte.servidor.persistencia.Dificuldade;
import missaomarte.servidor.persistencia.PartidaRegistrada;
import missaomarte.servidor.persistencia.PartidaRepositorio;
import missaomarte.servidor.persistencia.UsuarioRepositorio;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class ServicoPartida {

    public static final int LIMITE_PADRAO = 10;
    public static final int LIMITE_MAXIMO = 100;
    public static final String CABECALHO_IDEMPOTENCIA = "Idempotency-Key";

    private static final Pattern FORMATO_UUID =
            Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private final PartidaRepositorio partidas;
    private final UsuarioRepositorio usuarios;
    private final Clock clock;
    private final TransactionTemplate escrita;
    private final TransactionTemplate leitura;

    public ServicoPartida(PartidaRepositorio partidas, UsuarioRepositorio usuarios, Clock clock,
                          PlatformTransactionManager gerenteTransacao) {
        this.partidas = partidas;
        this.usuarios = usuarios;
        this.clock = clock;
        this.escrita = new TransactionTemplate(gerenteTransacao);
        this.leitura = new TransactionTemplate(gerenteTransacao);
        this.leitura.setReadOnly(true);
    }

    /**
     * Registra a partida. Com chave de idempotência, repetir a mesma chave (do mesmo usuário) devolve a partida
     * original sem gravar outra, mesmo que o corpo seja diferente. Não é transacional de propósito: após a violação
     * da unique numa corrida, a transação do insert fica inutilizável e a releitura precisa de uma nova.
     */
    public PartidaRegistro registrar(UsuarioAutenticado autor, DadosPartida dados, String chaveBruta) {
        String chave = normalizarChave(chaveBruta);
        if (chave != null) {
            var existente = buscarPorChave(autor.id(), chave);
            if (existente.isPresent()) {
                return new PartidaRegistro(existente.get(), false);
            }
        }
        try {
            return new PartidaRegistro(escrita.execute(status -> gravar(autor, dados, chave)), true);
        } catch (DataIntegrityViolationException e) {
            if (chave != null) {
                var vencedora = buscarPorChave(autor.id(), chave);
                if (vencedora.isPresent()) {
                    return new PartidaRegistro(vencedora.get(), false);
                }
            }
            throw e;
        }
    }

    private ResumoPartida gravar(UsuarioAutenticado autor, DadosPartida dados, String chave) {
        var usuario = usuarios.getReferenceById(autor.id());
        var partida = new PartidaRegistrada(usuario, dados.dificuldade(), dados.estado(), dados.pontuacao(),
                dados.movimentos(), dados.passageirosResgatados(), dados.tempoSegundos(),
                clock.instant().truncatedTo(ChronoUnit.MILLIS), chave);
        partidas.saveAndFlush(partida);
        return new ResumoPartida(partida.getId(), autor.nome(), partida.getDificuldade(), partida.getEstado(),
                partida.getPontuacao(), partida.getMovimentos(), partida.getPassageirosResgatados(),
                partida.getTempoSegundos(), partida.getRegistradaEm());
    }

    private Optional<ResumoPartida> buscarPorChave(Long usuarioId, String chave) {
        return Optional.ofNullable(leitura.execute(status ->
                partidas.buscarPorChave(usuarioId, chave).map(ResumoPartida::de).orElse(null)));
    }

    private static String normalizarChave(String chaveBruta) {
        if (chaveBruta == null) {
            return null;
        }
        String chave = chaveBruta.trim();
        if (!FORMATO_UUID.matcher(chave).matches()) {
            throw new DadosInvalidosException(CABECALHO_IDEMPOTENCIA, "Deve ser um UUID.");
        }
        return chave.toLowerCase(Locale.ROOT);
    }

    @Transactional(readOnly = true)
    public List<ResumoPartida> historico(UsuarioAutenticado autor, int limite) {
        validarLimite(limite);
        return partidas.historico(autor.id(), PageRequest.of(0, limite)).stream().map(ResumoPartida::de).toList();
    }

    @Transactional(readOnly = true)
    public List<ResumoPartida> ranking(Dificuldade dificuldade, int limite) {
        validarLimite(limite);
        var pagina = PageRequest.of(0, limite);
        var lista = dificuldade == null ? partidas.ranking(pagina) : partidas.rankingPorDificuldade(dificuldade, pagina);
        return lista.stream().map(ResumoPartida::de).toList();
    }

    private static void validarLimite(int limite) {
        if (limite < 1 || limite > LIMITE_MAXIMO) {
            throw new DadosInvalidosException("limite", "Deve estar entre 1 e " + LIMITE_MAXIMO + ".");
        }
    }
}
