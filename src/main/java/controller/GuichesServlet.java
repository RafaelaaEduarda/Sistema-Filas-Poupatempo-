package controller;

import java.io.IOException;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * GET /api/guiches
 * Lista os guichês com o serviço exclusivo de cada um e o atendente logado.
 * Usado como tabela de referência na tela de login (REG03-RF / REG04-RF).
 * É só leitura: o login continua sendo validado em POST /api/atendente.
 */
@WebServlet("/api/guiches")
public class GuichesServlet extends AtendenteBaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            responder(resp, HttpServletResponse.SC_OK, service.listarGuiches());
        } catch (Exception e) {
            tratarErro(resp, e);
        }
    }
}
