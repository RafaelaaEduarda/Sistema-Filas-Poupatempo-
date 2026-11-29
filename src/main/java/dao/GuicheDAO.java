package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import database.ConnectionFactory;
import dto.AtendenteDTO.GuicheItemDTO;
import model.Guiche;

/**
 * Acesso à tabela guiches.
 * Os métodos que recebem uma Connection participam de uma transação aberta
 * pelo Service (usada na chamada de senha).
 */
public class GuicheDAO {

    /** Busca um guichê pelo número (sem bloqueio). Retorna null se não existir. */
    public Guiche buscarPorNumero(int numero) throws SQLException {
        try (Connection conn = ConnectionFactory.getConnection()) {
            return buscar(conn, numero, false);
        }
    }

    /**
     * Busca o guichê e BLOQUEIA a linha (SELECT ... FOR UPDATE) até o fim da
     * transação. Impede que dois cliques do mesmo guichê processem a chamada
     * ao mesmo tempo e garante a leitura correta do contador de prioritárias.
     */
    public Guiche buscarParaAtualizacao(Connection conn, int numero) throws SQLException {
        return buscar(conn, numero, true);
    }

    private Guiche buscar(Connection conn, int numero, boolean bloquear) throws SQLException {
        String sql = "SELECT numero, atendente_nome, tipo_atendimento_id, contador_prio "
                + "FROM guiches WHERE numero = ?"
                + (bloquear ? " FOR UPDATE" : "");

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, numero);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new Guiche(
                        rs.getInt("numero"),
                        rs.getString("atendente_nome"),
                        rs.getInt("tipo_atendimento_id"),
                        rs.getInt("contador_prio"));
            }
        }
    }

    /** Nome do serviço exclusivo do guichê (JOIN com tipos_atendimento). */
    public String buscarNomeServico(int numeroGuiche) throws SQLException {
        String sql = "SELECT t.nome FROM guiches g "
                + "INNER JOIN tipos_atendimento t ON g.tipo_atendimento_id = t.id "
                + "WHERE g.numero = ?";

        try (Connection conn = ConnectionFactory.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, numeroGuiche);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getString("nome") : null;
            }
        }
    }

    /** Todos os guichês com o serviço de cada um e o atendente logado (tela de login). */
    public List<GuicheItemDTO> listarComServico() throws SQLException {
        String sql = "SELECT g.numero, g.tipo_atendimento_id, t.nome, g.atendente_nome "
                + "FROM guiches g "
                + "INNER JOIN tipos_atendimento t ON g.tipo_atendimento_id = t.id "
                + "ORDER BY g.numero";

        List<GuicheItemDTO> lista = new ArrayList<>();
        try (Connection conn = ConnectionFactory.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                lista.add(new GuicheItemDTO(
                        rs.getInt("numero"),
                        rs.getInt("tipo_atendimento_id"),
                        rs.getString("nome"),
                        rs.getString("atendente_nome")));
            }
        }
        return lista;
    }

    /** Grava o atendente logado no guichê (REG04-RF). Nome null = guichê fechado. */
    public void atualizarAtendente(int numero, String nomeAtendente) throws SQLException {
        String sql = "UPDATE guiches SET atendente_nome = ? WHERE numero = ?";

        try (Connection conn = ConnectionFactory.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            if (nomeAtendente == null) {
                stmt.setNull(1, Types.VARCHAR);
            } else {
                stmt.setString(1, nomeAtendente);
            }
            stmt.setInt(2, numero);
            stmt.executeUpdate();
        }
    }

    /** Atualiza quantas prioritárias seguidas o guichê chamou (RF07). */
    public void atualizarContador(Connection conn, int numero, int contador) throws SQLException {
        String sql = "UPDATE guiches SET contador_prio = ? WHERE numero = ?";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, contador);
            stmt.setInt(2, numero);
            stmt.executeUpdate();
        }
    }
}
