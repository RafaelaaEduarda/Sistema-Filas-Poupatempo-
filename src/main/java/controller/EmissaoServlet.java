package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import dto.EmissaoDTO.SenhaEmitidaDTO;
import dto.EmissaoDTO.SolicitacaoSenhaDTO;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import service.EmissaoService;

@WebServlet("/api/senhas")
public class EmissaoServlet extends HttpServlet {
    private final EmissaoService service = new EmissaoService();
    private final Gson gson = new Gson();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        try {
            SolicitacaoSenhaDTO solicitacao = gson.fromJson(req.getReader(), SolicitacaoSenhaDTO.class);
            SenhaEmitidaDTO senha = service.emitir(solicitacao);
            responder(resp, HttpServletResponse.SC_CREATED, senha);
        } catch (JsonParseException e) {
            responder(resp, HttpServletResponse.SC_BAD_REQUEST, Map.of("erro", "JSON inválido."));
        } catch (IllegalArgumentException e) {
            responder(resp, HttpServletResponse.SC_BAD_REQUEST, Map.of("erro", e.getMessage()));
        } catch (SQLException | IllegalStateException e) {
            getServletContext().log("Falha ao emitir senha.", e);
            responder(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    Map.of("erro", "Não foi possível emitir a senha."));
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            SenhaEmitidaDTO senha = service.consultar(req.getParameter("codigo"));
            if (senha == null) {
                responder(resp, HttpServletResponse.SC_NOT_FOUND, Map.of("erro", "Senha não encontrada."));
                return;
            }
            responder(resp, HttpServletResponse.SC_OK, senha);
        } catch (IllegalArgumentException e) {
            responder(resp, HttpServletResponse.SC_BAD_REQUEST, Map.of("erro", e.getMessage()));
        } catch (SQLException | IllegalStateException e) {
            getServletContext().log("Falha ao consultar senha.", e);
            responder(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    Map.of("erro", "Não foi possível consultar a senha."));
        }
    }

    private void responder(HttpServletResponse resp, int status, Object corpo) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        gson.toJson(corpo, resp.getWriter());
    }
}
