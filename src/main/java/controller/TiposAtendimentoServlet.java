package controller;

import java.io.IOException;
import java.sql.SQLException;

import com.google.gson.Gson;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import service.EmissaoService;

@WebServlet("/api/tipos-atendimento")
public class TiposAtendimentoServlet extends HttpServlet {
    private final EmissaoService service = new EmissaoService();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        try {
            resp.setStatus(HttpServletResponse.SC_OK);
            gson.toJson(service.listarTipos(), resp.getWriter());
        } catch (SQLException e) {
            getServletContext().log("Falha ao listar tipos de atendimento.", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            gson.toJson(java.util.Map.of("erro", "Não foi possível carregar os serviços."), resp.getWriter());
        }
    }
}
