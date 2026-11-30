package service;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;

import dao.EmissaoDAO;
import dao.EmissaoDAO.DadosAcompanhamento;
import dto.EmissaoDTO.SenhaEmitidaDTO;
import dto.EmissaoDTO.SolicitacaoSenhaDTO;
import dto.EmissaoDTO.TipoAtendimentoDTO;
import model.StatusSenha;
import model.TipoAtendimento;

public class EmissaoService {
    private static final DateTimeFormatter FORMATO_HORARIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final EmissaoDAO emissaoDAO = new EmissaoDAO();

    public List<TipoAtendimentoDTO> listarTipos() throws SQLException {
        return emissaoDAO.listarTipos().stream()
                .map(this::paraDTO)
                .toList();
    }

    public SenhaEmitidaDTO emitir(SolicitacaoSenhaDTO solicitacao) throws SQLException {
        if (solicitacao == null || solicitacao.getTipoAtendimentoId() == null
                || solicitacao.getTipoAtendimentoId() < 1 || solicitacao.getPrioritaria() == null) {
            throw new IllegalArgumentException("Selecione o serviço e informe a condição de prioridade.");
        }

        String codigo = emissaoDAO.emitirSenha(
                solicitacao.getTipoAtendimentoId(),
                solicitacao.getPrioritaria());
        return paraDTO(emissaoDAO.buscarAcompanhamento(codigo));
    }

    public SenhaEmitidaDTO consultar(String codigo) throws SQLException {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("Informe o código da senha.");
        }

        DadosAcompanhamento dados = emissaoDAO.buscarAcompanhamento(codigo.trim());
        return dados == null ? null : paraDTO(dados);
    }

    private TipoAtendimentoDTO paraDTO(TipoAtendimento tipo) {
        return new TipoAtendimentoDTO(tipo.getId(), tipo.getNome());
    }

    private SenhaEmitidaDTO paraDTO(DadosAcompanhamento dados) {
        if (dados == null) {
            throw new IllegalStateException("A senha emitida não foi encontrada após a gravação.");
        }

        StatusSenha status = StatusSenha.doBanco(dados.status());
        Integer estimativa = 1;
        if (status == StatusSenha.AGUARDANDO
                && dados.duracaoMediaSegundos() != null
                && dados.duracaoMediaSegundos() > 0
                && dados.guichesAtivos() > 0) {
            int pessoasEstimadasNaFrente = Math.max(0, dados.totalAguardando() - 1)
                    + dados.atendimentosAtivos();
            double segundosEstimados = pessoasEstimadasNaFrente * dados.duracaoMediaSegundos()
                    / dados.guichesAtivos();
            estimativa = Math.max(1, (int) Math.ceil(segundosEstimados / 60.0));
        }

        return new SenhaEmitidaDTO(
                dados.codigo(),
                dados.tipoAtendimento(),
                dados.prioritaria(),
                status.getValorBanco(),
                dados.emissaoHorario().toLocalDateTime().format(FORMATO_HORARIO),
                dados.pessoasNaFrente(),
                estimativa);
    }
}
