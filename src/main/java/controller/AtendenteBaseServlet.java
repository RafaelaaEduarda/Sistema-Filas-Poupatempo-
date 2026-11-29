package controller;

import java.io.IOException;
import java.util.Map;

import com.google.gson.Gson;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import service.AtendenteService;

/**
 * Base de todos os Servlets do módulo Atendente.
 * Reúne o que é comum: leitura do guichê na sessão, escrita de JSON e
 * conversão de exceções em códigos HTTP.
 */
public abstract class AtendenteBaseServlet extends HttpServlet {

    /** Nomes dos atributos guardados na sessão HTTP. */
    public static final String SESSAO_GUICHE = "guicheNumero";
    public static final String SESSAO_ATENDENTE = "atendenteNome";

    protected final AtendenteService service = new AtendenteService();
    protected final Gson gson = new Gson();

    /** Lê o número do guichê da sessão; null se o atendente não fez login. */
    protected Integer guicheDaSessao(HttpServletRequest req) {
        HttpSession sessao = req.getSession(false);
        return sessao == null ? null : (Integer) sessao.getAttribute(SESSAO_GUICHE);
    }

    protected void responder(HttpServletResponse resp, int status, Object corpo) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        gson.toJson(corpo, resp.getWriter());
    }

    /**
     * IllegalArgumentException -> 400 (dados inválidos)
     * IllegalStateException    -> 409 (ação não permitida no estado atual)
     * SQLException / outras    -> 500 (erro no servidor/banco)
     */
    protected void tratarErro(HttpServletResponse resp, Exception e) throws IOException {
        if (e instanceof IllegalArgumentException) {
            responder(resp, HttpServletResponse.SC_BAD_REQUEST, Map.of("erro", e.getMessage()));
        } else if (e instanceof IllegalStateException) {
            responder(resp, HttpServletResponse.SC_CONFLICT, Map.of("erro", e.getMessage()));
        } else {
            e.printStackTrace();
            responder(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    Map.of("erro", "Erro ao acessar o banco de dados."));
        }
    }
}
