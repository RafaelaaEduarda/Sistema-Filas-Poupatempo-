package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import database.ConnectionFactory;
import dto.PainelDTO.ChamadaItemDTO;

public class SenhaDAO {
    public List<ChamadaItemDTO> buscarUltimasChamadas(int limite) throws SQLException {
        List<ChamadaItemDTO> lista = new ArrayList<>();

        String sql = "SELECT s.codigo_senha, s.guiche_numero, t.nome AS tipo_nome, s.prioritaria, s.status " +
                "FROM senhas s " +
                "INNER JOIN tipos_atendimento t ON s.tipo_atendimento_id = t.id " +
                "WHERE s.status IN ('CHAMADA', 'EM ATENDIMENTO', 'FINALIZADA') " +
                "AND s.guiche_numero IS NOT NULL " +
                "ORDER BY s.chamada_horario DESC, s.id DESC " +
                "LIMIT ?";

        try (Connection conn = ConnectionFactory.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, limite);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    ChamadaItemDTO item = new ChamadaItemDTO(
                            rs.getString("codigo_senha"),
                            rs.getInt("guiche_numero"),
                            rs.getString("tipo_nome"),
                            rs.getBoolean("prioritaria"),
                            rs.getString("status"));
                    lista.add(item);
                }
            }
        }
        return lista;
    }
}
