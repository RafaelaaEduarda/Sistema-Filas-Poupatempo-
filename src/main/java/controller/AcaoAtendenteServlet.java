package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Base dos Servlets dos botões (chamar, iniciar, finalizar, ausente).
 *
 * O guichê é lido da SESSÃO do servidor (gravada no login). A requisição
 * não leva nenhum parâmetro e o corpo é ignorado, então o atendente não
 * consegue informar guichê nem escolher senha (RNF06).
 *
 * A resposta já traz o estado atualizado do guichê ("estado"), para a tela
 * não precisar fazer uma segunda requisição depois de cada botão.
 */
public abstract class AcaoAtendenteServlet extends AtendenteBaseServlet {

    /** Cada botão implementa apenas a sua ação. */
    protected abstract Map<String, Object> executar(int numeroGuiche) throws SQLException;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer guiche = guicheDaSessao(req);
        if (guiche == null) {
            responder(resp, HttpServletResponse.SC_UNAUTHORIZED,
                    Map.of("erro", "Faça a identificação do guichê primeiro."));
            return;
        }

        try {
            Map<String, Object> resposta = new HashMap<>(executar(guiche));
            try {
                resposta.put("estado", service.obterEstado(guiche));
            } catch (Exception e) {
                // A ação já foi feita; sem "estado", a tela busca de novo sozinha
                e.printStackTrace();
            }
            responder(resp, HttpServletResponse.SC_OK, resposta);
        } catch (Exception e) {
            tratarErro(resp, e);
        }
    }
}
