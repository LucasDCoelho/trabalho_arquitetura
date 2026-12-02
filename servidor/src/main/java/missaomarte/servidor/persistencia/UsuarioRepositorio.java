package missaomarte.servidor.persistencia;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepositorio extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByNomeNormalizado(String nomeNormalizado);

    Optional<Usuario> findByGoogleSub(String googleSub);

    boolean existsByNomeNormalizado(String nomeNormalizado);
}
