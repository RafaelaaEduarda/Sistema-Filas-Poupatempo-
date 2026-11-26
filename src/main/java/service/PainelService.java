package service;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import dao.SenhaDAO;
import dto.PainelDTO;
import dto.PainelDTO.ChamadaItemDTO;

public class PainelService {
    private final SenhaDAO senhaDAO;

    public PainelService() {
        this.senhaDAO = new SenhaDAO();
    }

    public PainelDTO obterDadosPainel() throws SQLException {
        // Busca as últimas 6 chamadas (1 para destaque + 5 para o histórico)
        List<ChamadaItemDTO> ultimas = senhaDAO.buscarUltimasChamadas(6);

        ChamadaItemDTO senhaAtual = null;
        List<ChamadaItemDTO> historico = new ArrayList<>();

        if (!ultimas.isEmpty()) {
            senhaAtual = ultimas.get(0); // A mais recente vai para o destaque
            if (ultimas.size() > 1) {
                historico = ultimas.subList(1, ultimas.size()); // As demais vão para o histórico
            }
        }

        return new PainelDTO(senhaAtual, historico);
    }
}
