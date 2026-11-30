package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import database.ConnectionFactory;
import model.StatusSenha;
import model.TipoAtendimento;

public class EmissaoDAO {

    public List<TipoAtendimento> listarTipos() throws SQLException {
        String sql = "SELECT id, nome, sigla FROM tipos_atendimento ORDER BY nome";
        List<TipoAtendimento> tipos = new ArrayList<>();

        try (Connection conn = ConnectionFactory.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                tipos.add(new TipoAtendimento(
                        rs.getInt("id"),
                        rs.getString("nome"),
                        rs.getString("sigla")));
            }
        }
        return tipos;
    }

    public String emitirSenha(int tipoAtendimentoId, boolean prioritaria) throws SQLException {
        try (Connection conn = ConnectionFactory.getConnection()) {
            conn.setAutoCommit(false);
            try {
                TipoAtendimento tipo = buscarTipoParaAtualizacao(conn, tipoAtendimentoId);
                if (tipo == null) {
                    throw new IllegalArgumentException("O serviço selecionado não existe.");
                }

                String classe = prioritaria ? "P" : "N";
                String prefixo = tipo.getSigla() + "-" + classe;
                long proximoNumero = buscarProximoNumero(conn, tipoAtendimentoId, prioritaria,
                        tipo.getSigla(), classe) + 1;
                String codigo = prefixo + String.format(Locale.ROOT, "%03d", proximoNumero);
                LocalDateTime emissaoHorario = LocalDateTime.now(ZoneId.of("America/Sao_Paulo"));

                String sql = "INSERT INTO senhas "
                        + "(codigo_senha, tipo_atendimento_id, prioritaria, status, emissao_horario) "
                        + "VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, codigo);
                    stmt.setInt(2, tipoAtendimentoId);
                    stmt.setBoolean(3, prioritaria);
                    stmt.setString(4, StatusSenha.AGUARDANDO.getValorBanco());
                    stmt.setObject(5, emissaoHorario);
                    if (stmt.executeUpdate() != 1) {
                        throw new SQLException("A senha não foi inserida.");
                    }
                }

                conn.commit();
                return codigo;
            } catch (SQLException | RuntimeException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }
        }
    }

    public DadosAcompanhamento buscarAcompanhamento(String codigo) throws SQLException {
        String sql = "SELECT s.id, s.codigo_senha, s.tipo_atendimento_id, t.nome AS tipo_nome, "
                + "s.prioritaria, s.status, s.emissao_horario "
                + "FROM senhas s INNER JOIN tipos_atendimento t ON t.id = s.tipo_atendimento_id "
                + "WHERE s.codigo_senha = ?";

        try (Connection conn = ConnectionFactory.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, codigo);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                int id = rs.getInt("id");
                int tipoId = rs.getInt("tipo_atendimento_id");
                boolean prioritaria = rs.getBoolean("prioritaria");
                String status = rs.getString("status");
                LocalDateTime emissaoHorario = rs.getObject("emissao_horario", LocalDateTime.class);
                String codigoEncontrado = rs.getString("codigo_senha");
                String tipoNome = rs.getString("tipo_nome");
                if (emissaoHorario == null) {
                    throw new SQLException("A senha não possui horário de emissão.");
                }

                rs.close();
                int pessoasNaFrente = StatusSenha.AGUARDANDO.getValorBanco().equals(status)
                        ? contarNaFrente(conn, id, tipoId, prioritaria, emissaoHorario)
                        : 0;

                return new DadosAcompanhamento(
                        codigoEncontrado,
                        tipoNome,
                        prioritaria,
                        status,
                        emissaoHorario,
                        pessoasNaFrente);
            }
        }
    }

    private TipoAtendimento buscarTipoParaAtualizacao(Connection conn, int tipoId) throws SQLException {
        String sql = "SELECT id, nome, sigla FROM tipos_atendimento WHERE id = ? FOR UPDATE";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, tipoId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next()
                        ? new TipoAtendimento(rs.getInt("id"), rs.getString("nome"), rs.getString("sigla"))
                        : null;
            }
        }
    }

    private long buscarProximoNumero(Connection conn, int tipoId, boolean prioritaria, String sigla, String classe)
            throws SQLException {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(codigo_senha, ?) AS UNSIGNED)), 0) "
                + "FROM senhas WHERE tipo_atendimento_id = ? AND prioritaria = ? "
                + "AND codigo_senha LIKE ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, sigla.length() + 3);
            stmt.setInt(2, tipoId);
            stmt.setBoolean(3, prioritaria);
            stmt.setString(4, sigla + "-" + classe + "%");
            try (ResultSet rs = stmt.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private int contarNaFrente(
            Connection conn, int id, int tipoId, boolean prioritaria, LocalDateTime emissaoHorario)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM senhas "
                + "WHERE tipo_atendimento_id = ? AND prioritaria = ? AND status = 'AGUARDANDO' "
                + "AND (emissao_horario < ? OR (emissao_horario = ? AND id < ?))";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, tipoId);
            stmt.setBoolean(2, prioritaria);
            stmt.setObject(3, emissaoHorario);
            stmt.setObject(4, emissaoHorario);
            stmt.setInt(5, id);
            try (ResultSet rs = stmt.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public record DadosAcompanhamento(
            String codigo,
            String tipoAtendimento,
            boolean prioritaria,
            String status,
            LocalDateTime emissaoHorario,
            int pessoasNaFrente) {
    }
}
