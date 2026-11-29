package controller;

import java.sql.SQLException;
import java.util.Map;

import jakarta.servlet.annotation.WebServlet;

/**
 * POST /api/atendente/ausente  (RF04)
 * Transição: CHAMADA -> AUSENTE. Grava o horário correspondente (RNF04).
 */
@WebServlet("/api/atendente/ausente")
public class MarcarAusenteServlet extends AcaoAtendenteServlet {

    @Override
    protected Map<String, Object> executar(int numeroGuiche) throws SQLException {
        String codigo = service.marcarAusente(numeroGuiche);
        return Map.of("mensagem", String.format("Senha %s marcada como ausente.", codigo));
    }
}
