package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import database.ConnectionFactory;
import dto.PainelDTO.ChamadaItemDTO;
import model.Senha;
import model.StatusSenha;

public class SenhaDAO {

    // =================================================================
    // Módulo Painel
    // =================================================================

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

    // =================================================================
    // Módulo Atendente
    // =================================================================

    private static final String COLUNAS = "id, codigo_senha, tipo_atendimento_id, prioritaria, status, "
            + "guiche_numero, emissao_horario, chamada_horario, inicio_horario, termino_horario";

    /**
     * Busca a senha mais antiga AGUARDANDO de uma fila (tipo + prioridade) e
     * BLOQUEIA a linha até o fim da transação (SELECT ... FOR UPDATE).
     * Enquanto a transação de um atendente não termina, outro atendente que
     * tente ler a mesma linha com FOR UPDATE fica esperando (RNF03).
     */
    public Senha buscarProximaAguardando(Connection conn, int tipoAtendimentoId, boolean prioritaria)
            throws SQLException {
        String sql = "SELECT " + COLUNAS + " FROM senhas "
                + "WHERE tipo_atendimento_id = ? AND prioritaria = ? AND status = 'AGUARDANDO' "
                + "ORDER BY emissao_horario, id "
                + "LIMIT 1 FOR UPDATE";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, tipoAtendimentoId);
            stmt.setBoolean(2, prioritaria);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    /**
     * Marca a senha como CHAMADA para o guichê e grava chamada_horario.
     * O "AND status = 'AGUARDANDO'" é uma segunda trava: se outra transação
     * já chamou a senha, nenhuma linha é alterada e o método retorna false.
     */
    public boolean marcarComoChamada(Connection conn, int senhaId, int numeroGuiche) throws SQLException {
        String sql = "UPDATE senhas SET status = 'CHAMADA', guiche_numero = ?, chamada_horario = ? "
                + "WHERE id = ? AND status = 'AGUARDANDO'";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, numeroGuiche);
            stmt.setObject(2, horarioAtualSaoPaulo());
            stmt.setInt(3, senhaId);
            return stmt.executeUpdate() == 1;
        }
    }

    /** Senha que o guichê está tratando agora (CHAMADA ou EM ATENDIMENTO), ou null. */
    public Senha buscarSenhaAtivaDoGuiche(int numeroGuiche) throws SQLException {
        try (Connection conn = ConnectionFactory.getConnection()) {
            return buscarSenhaAtivaDoGuiche(conn, numeroGuiche);
        }
    }

    public Senha buscarSenhaAtivaDoGuiche(Connection conn, int numeroGuiche) throws SQLException {
        String sql = "SELECT " + COLUNAS + " FROM senhas "
                + "WHERE guiche_numero = ? AND status IN ('CHAMADA', 'EM ATENDIMENTO') "
                + "ORDER BY chamada_horario DESC, id DESC LIMIT 1";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, numeroGuiche);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    /**
     * Muda o status de uma senha e grava o horário correspondente (RNF04):
     *   EM ATENDIMENTO -> inicio_horario
     *   FINALIZADA / AUSENTE -> termino_horario
     * O "AND status = ?" garante no banco que a senha ainda está no estado
     * esperado (RNF07). Retorna false se nada foi alterado.
     */
    public boolean atualizarStatus(int senhaId, StatusSenha atual, StatusSenha novo) throws SQLException {
        String colunaHorario;
        switch (novo) {
            case EM_ATENDIMENTO:
                colunaHorario = "inicio_horario";
                break;
            case FINALIZADA:
            case AUSENTE:
                colunaHorario = "termino_horario";
                break;
            default:
                throw new IllegalArgumentException("Transição não suportada por este método: " + novo);
        }

        String sql = "UPDATE senhas SET status = ?, " + colunaHorario + " = ? "
                + "WHERE id = ? AND status = ?";

        try (Connection conn = ConnectionFactory.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, novo.getValorBanco());
            stmt.setObject(2, horarioAtualSaoPaulo());
            stmt.setInt(3, senhaId);
            stmt.setString(4, atual.getValorBanco());
            return stmt.executeUpdate() == 1;
        }
    }

    /** Senhas AGUARDANDO de um serviço, na ordem de emissão (RF05). */
    public List<Senha> listarAguardando(int tipoAtendimentoId) throws SQLException {
        String sql = "SELECT " + COLUNAS + " FROM senhas "
                + "WHERE tipo_atendimento_id = ? AND status = 'AGUARDANDO' "
                + "ORDER BY emissao_horario, id";

        List<Senha> lista = new ArrayList<>();
        try (Connection conn = ConnectionFactory.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, tipoAtendimentoId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    /** Converte a linha atual do ResultSet em um objeto Senha (Model). */
    private Senha mapear(ResultSet rs) throws SQLException {
        Senha s = new Senha();
        s.setId(rs.getInt("id"));
        s.setCodigoSenha(rs.getString("codigo_senha"));
        s.setTipoAtendimentoId(rs.getInt("tipo_atendimento_id"));
        s.setPrioritaria(rs.getBoolean("prioritaria"));
        s.setStatus(rs.getString("status"));
        int guiche = rs.getInt("guiche_numero");
        s.setGuicheNumero(rs.wasNull() ? null : guiche);
        s.setEmissaoHorario(lerHorario(rs, "emissao_horario"));
        s.setChamadaHorario(lerHorario(rs, "chamada_horario"));
        s.setInicioHorario(lerHorario(rs, "inicio_horario"));
        s.setTerminoHorario(lerHorario(rs, "termino_horario"));
        return s;
    }

    private LocalDateTime horarioAtualSaoPaulo() {
        return LocalDateTime.now(ZoneId.of("America/Sao_Paulo"));
    }

    private Timestamp lerHorario(ResultSet rs, String coluna) throws SQLException {
        LocalDateTime horario = rs.getObject(coluna, LocalDateTime.class);
        return horario == null ? null : Timestamp.valueOf(horario);
    }
}
