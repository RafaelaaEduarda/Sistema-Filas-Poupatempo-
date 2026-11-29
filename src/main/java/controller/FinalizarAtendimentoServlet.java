package controller;

import java.sql.SQLException;
import java.util.Map;

import jakarta.servlet.annotation.WebServlet;

/**
 * POST /api/atendente/finalizar  (RF04)
 * Transição: EM ATENDIMENTO -> FINALIZADA. Grava o horário correspondente (RNF04).
 */
@WebServlet("/api/atendente/finalizar")
public class FinalizarAtendimentoServlet extends AcaoAtendenteServlet {

    @Override
    protected Map<String, Object> executar(int numeroGuiche) throws SQLException {
        String codigo = service.finalizarAtendimento(numeroGuiche);
        return Map.of("mensagem", String.format("Atendimento da senha %s finalizado.", codigo));
    }
}
