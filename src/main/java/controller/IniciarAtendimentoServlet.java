package controller;

import java.sql.SQLException;
import java.util.Map;

import jakarta.servlet.annotation.WebServlet;

/**
 * POST /api/atendente/iniciar  (RF04)
 * Transição: CHAMADA -> EM ATENDIMENTO. Grava o horário correspondente (RNF04).
 */
@WebServlet("/api/atendente/iniciar")
public class IniciarAtendimentoServlet extends AcaoAtendenteServlet {

    @Override
    protected Map<String, Object> executar(int numeroGuiche) throws SQLException {
        String codigo = service.iniciarAtendimento(numeroGuiche);
        return Map.of("mensagem", String.format("Atendimento da senha %s iniciado.", codigo));
    }
}
