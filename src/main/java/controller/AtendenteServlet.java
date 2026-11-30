package controller;

import java.io.IOException;
import java.util.Map;

import com.google.gson.JsonParseException;

import dto.AtendenteDTO.LoginDTO;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.Guiche;

/**
 * /api/atendente
 *   POST   -> login do guichê (REG04-RF): valida e grava o guichê na sessão
 *   GET    -> estado do guichê + fila aguardando (RF05), consultado via AJAX
 *   DELETE -> sair do guichê
 */
@WebServlet("/api/atendente")
public class AtendenteServlet extends AtendenteBaseServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        try {
            LoginDTO dados = gson.fromJson(req.getReader(), LoginDTO.class);
            Guiche guiche = service.entrar(dados);

            // Cria uma sessão nova e guarda o guichê nela
            HttpSession antiga = req.getSession(false);
            if (antiga != null) {
                antiga.invalidate();
            }
            HttpSession sessao = req.getSession(true);
            sessao.setAttribute(SESSAO_GUICHE, guiche.getNumero());
            sessao.setAttribute(SESSAO_ATENDENTE, guiche.getAtendenteNome());

            // Já devolve o estado do guichê, evitando uma segunda requisição
            responder(resp, HttpServletResponse.SC_OK, Map.of(
                    "mensagem", "Guichê " + guiche.getNumero() + " aberto.",
                    "estado", service.obterEstado(guiche.getNumero())));

        } catch (JsonParseException e) {
            responder(resp, HttpServletResponse.SC_BAD_REQUEST, Map.of("erro", "JSON inválido."));
        } catch (Exception e) {
            tratarErro(resp, e);
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer guiche = guicheDaSessao(req);
        if (guiche == null) {
            responder(resp, HttpServletResponse.SC_UNAUTHORIZED, Map.of("erro", "Guichê não identificado."));
            return;
        }
        try {
            responder(resp, HttpServletResponse.SC_OK, service.obterEstado(guiche));
        } catch (Exception e) {
            tratarErro(resp, e);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer guiche = guicheDaSessao(req);
        if (guiche == null) {
            responder(resp, HttpServletResponse.SC_OK, Map.of("mensagem", "Sessão encerrada."));
            return;
        }
        try {
            service.sair(guiche);
            req.getSession().invalidate();
            responder(resp, HttpServletResponse.SC_OK, Map.of("mensagem", "Guichê fechado."));
        } catch (Exception e) {
            tratarErro(resp, e);
        }
    }
}
