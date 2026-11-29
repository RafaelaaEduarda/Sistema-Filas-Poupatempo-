package controller;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

import dto.AtendenteDTO.SenhaItemDTO;
import jakarta.servlet.annotation.WebServlet;

/**
 * POST /api/atendente/chamar  (RF03)
 * Gatilho sem parâmetros: o servidor decide qual senha chamar (RNF06).
 */
@WebServlet("/api/atendente/chamar")
public class ChamarSenhaServlet extends AcaoAtendenteServlet {

    @Override
    protected Map<String, Object> executar(int numeroGuiche) throws SQLException {
        SenhaItemDTO senha = service.chamarProxima(numeroGuiche);

        Map<String, Object> resposta = new HashMap<>();
        if (senha == null) {
            resposta.put("mensagem", "Não há senhas aguardando para este serviço.");
        } else {
            resposta.put("mensagem", "Senha " + senha.getCodigoSenha() + " chamada.");
            resposta.put("senha", senha);
        }
        return resposta;
    }
}
