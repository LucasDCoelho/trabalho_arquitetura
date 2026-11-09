package missaomarte.servidor.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import missaomarte.servidor.aplicacao.DadosPartida;
import missaomarte.servidor.persistencia.Dificuldade;
import missaomarte.servidor.persistencia.EstadoFinal;

public record NovaPartidaRequisicao(
        @NotNull(message = "A dificuldade é obrigatória.") Dificuldade dificuldade,
        @NotNull(message = "O estado é obrigatório.") EstadoFinal estado,
        @NotNull(message = "A pontuação é obrigatória.")
        @Min(value = -1000000, message = "A pontuação deve estar entre -1000000 e 1000000.")
        @Max(value = 1000000, message = "A pontuação deve estar entre -1000000 e 1000000.") Integer pontuacao,
        @NotNull(message = "Os movimentos são obrigatórios.")
        @Min(value = 0, message = "Os movimentos devem estar entre 0 e 1000000.")
        @Max(value = 1000000, message = "Os movimentos devem estar entre 0 e 1000000.") Integer movimentos,
        @NotNull(message = "Os passageiros resgatados são obrigatórios.")
        @Min(value = 0, message = "Os passageiros resgatados devem estar entre 0 e 1000.")
        @Max(value = 1000, message = "Os passageiros resgatados devem estar entre 0 e 1000.") Integer passageirosResgatados,
        @NotNull(message = "O tempo em segundos é obrigatório.")
        @Min(value = 0, message = "O tempo deve estar entre 0 e 86400 segundos.")
        @Max(value = 86400, message = "O tempo deve estar entre 0 e 86400 segundos.") Long tempoSegundos) {

    DadosPartida paraDados() {
        return new DadosPartida(dificuldade, estado, pontuacao, movimentos, passageirosResgatados, tempoSegundos);
    }
}
