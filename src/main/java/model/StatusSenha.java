package model;

import java.util.Set;

/**
 * Estados possíveis de uma senha (RNF07).
 *
 * O enum restringe, no lado do servidor Java, o domínio de estados aos 5
 * valores permitidos e define quais transições são válidas. No banco de
 * dados, a coluna senhas.status é um ENUM com os mesmos 5 valores, então a
 * restrição existe nas duas camadas.
 *
 * Ciclo de vida:
 *   AGUARDANDO -> CHAMADA -> EM ATENDIMENTO -> FINALIZADA
 *                    |
 *                    +--> AUSENTE
 */
public enum StatusSenha {

    AGUARDANDO("AGUARDANDO"),
    CHAMADA("CHAMADA"),
    EM_ATENDIMENTO("EM ATENDIMENTO"),
    FINALIZADA("FINALIZADA"),
    AUSENTE("AUSENTE");

    // Texto exatamente como está gravado no ENUM do banco
    private final String valorBanco;

    StatusSenha(String valorBanco) {
        this.valorBanco = valorBanco;
    }

    public String getValorBanco() {
        return valorBanco;
    }

    /** Converte o texto vindo do banco para o enum. Rejeita qualquer valor fora do domínio. */
    public static StatusSenha doBanco(String valor) {
        for (StatusSenha s : values()) {
            if (s.valorBanco.equals(valor)) {
                return s;
            }
        }
        throw new IllegalStateException("Status de senha desconhecido: " + valor);
    }

    /** Estados para os quais é permitido ir a partir do estado atual. */
    public Set<StatusSenha> proximosPermitidos() {
        switch (this) {
            case AGUARDANDO:
                return Set.of(CHAMADA);
            case CHAMADA:
                return Set.of(EM_ATENDIMENTO, AUSENTE);
            case EM_ATENDIMENTO:
                return Set.of(FINALIZADA);
            default:
                return Set.of(); // FINALIZADA e AUSENTE são estados finais
        }
    }

    public boolean podeIrPara(StatusSenha novo) {
        return proximosPermitidos().contains(novo);
    }
}
