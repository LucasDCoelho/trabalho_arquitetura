package missaomarte.dominio.partida;

import java.util.List;
import java.util.Optional;
import missaomarte.dominio.Passageiro;

/** Retorno de {@link Partida#executar(Comando)}: eventos em ordem + passageiro embarcado, se houver. */
public record ResultadoTurno(List<Evento> eventos, Passageiro embarcado, EstadoPartida estado) {

    public ResultadoTurno {
        eventos = List.copyOf(eventos);
    }

    public boolean teve(Evento evento) {
        return eventos.contains(evento);
    }

    public Optional<Passageiro> passageiroEmbarcado() {
        return Optional.ofNullable(embarcado);
    }
}
