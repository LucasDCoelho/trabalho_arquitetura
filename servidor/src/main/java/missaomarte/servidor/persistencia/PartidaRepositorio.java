package missaomarte.servidor.persistencia;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PartidaRepositorio extends JpaRepository<PartidaRegistrada, Long> {

    String ORDEM_RANKING = " order by p.pontuacao desc, p.tempoSegundos asc, p.registradaEm asc, p.id asc";

    @Query("select p from PartidaRegistrada p join fetch p.usuario "
            + "where p.estado = missaomarte.servidor.persistencia.EstadoFinal.VITORIA" + ORDEM_RANKING)
    List<PartidaRegistrada> ranking(Pageable pagina);

    @Query("select p from PartidaRegistrada p join fetch p.usuario "
            + "where p.estado = missaomarte.servidor.persistencia.EstadoFinal.VITORIA "
            + "and p.dificuldade = :dificuldade" + ORDEM_RANKING)
    List<PartidaRegistrada> rankingPorDificuldade(@Param("dificuldade") Dificuldade dificuldade, Pageable pagina);

    @Query("select p from PartidaRegistrada p join fetch p.usuario where p.usuario.id = :usuarioId "
            + "order by p.registradaEm desc, p.id desc")
    List<PartidaRegistrada> historico(@Param("usuarioId") Long usuarioId, Pageable pagina);

    @Query("select p from PartidaRegistrada p join fetch p.usuario "
            + "where p.usuario.id = :usuarioId and p.chaveIdempotencia = :chave")
    Optional<PartidaRegistrada> buscarPorChave(@Param("usuarioId") Long usuarioId, @Param("chave") String chave);
}
