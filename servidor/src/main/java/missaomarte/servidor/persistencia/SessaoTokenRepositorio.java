package missaomarte.servidor.persistencia;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SessaoTokenRepositorio extends JpaRepository<SessaoToken, Long> {

    @Query("select s from SessaoToken s join fetch s.usuario where s.tokenHash = :hash")
    Optional<SessaoToken> buscarPorHash(@Param("hash") String hash);

    @Modifying
    @Query("delete from SessaoToken s where s.tokenHash = :hash")
    int apagarPorHash(@Param("hash") String hash);
}
