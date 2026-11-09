package missaomarte.servidor.aplicacao;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;
import missaomarte.servidor.persistencia.Dificuldade;
import missaomarte.servidor.persistencia.PartidaRegistrada;
import missaomarte.servidor.persistencia.PartidaRepositorio;
import missaomarte.servidor.persistencia.UsuarioRepositorio;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServicoPartida {

    public static final int LIMITE_PADRAO = 10;
    public static final int LIMITE_MAXIMO = 100;

    private final PartidaRepositorio partidas;
    private final UsuarioRepositorio usuarios;
    private final Clock clock;

    public ServicoPartida(PartidaRepositorio partidas, UsuarioRepositorio usuarios, Clock clock) {
        this.partidas = partidas;
        this.usuarios = usuarios;
        this.clock = clock;
    }

    @Transactional
    public ResumoPartida registrar(UsuarioAutenticado autor, DadosPartida dados) {
        var usuario = usuarios.getReferenceById(autor.id());
        var partida = new PartidaRegistrada(usuario, dados.dificuldade(), dados.estado(), dados.pontuacao(),
                dados.movimentos(), dados.passageirosResgatados(), dados.tempoSegundos(),
                clock.instant().truncatedTo(ChronoUnit.MILLIS));
        partidas.saveAndFlush(partida);
        return new ResumoPartida(partida.getId(), autor.nome(), partida.getDificuldade(), partida.getEstado(),
                partida.getPontuacao(), partida.getMovimentos(), partida.getPassageirosResgatados(),
                partida.getTempoSegundos(), partida.getRegistradaEm());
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
