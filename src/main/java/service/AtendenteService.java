package service;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import dao.GuicheDAO;
import dao.SenhaDAO;
import database.ConnectionFactory;
import dto.AtendenteDTO.EstadoGuicheDTO;
import dto.AtendenteDTO.GuicheItemDTO;
import dto.AtendenteDTO.LoginDTO;
import dto.AtendenteDTO.SenhaItemDTO;
import model.Guiche;
import model.Senha;
import model.StatusSenha;

/**
 * Regras de negócio da interface do Atendente:
 * login do guichê, consulta da fila e mudanças de estado da senha.
 * A chamada da próxima senha fica no FilaService.
 */
public class AtendenteService {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final GuicheDAO guicheDAO = new GuicheDAO();
    private final SenhaDAO senhaDAO = new SenhaDAO();
    private final FilaService filaService = new FilaService();

    // -----------------------------------------------------------------
    // Login / saída (REG03-RF, REG04-RF)
    // -----------------------------------------------------------------

    /** Tabela de referência exibida no login: guichê, serviço e quem está logado. */
    public List<GuicheItemDTO> listarGuiches() throws SQLException {
        return guicheDAO.listarComServico();
    }

    /**
     * Valida os dados de login e verifica a permissão do guichê: o serviço
     * escolhido precisa ser o serviço exclusivo cadastrado para aquele guichê.
     */
    public Guiche entrar(LoginDTO dados) throws SQLException {
        if (dados == null || dados.getNomeAtendente() == null || dados.getNomeAtendente().isBlank()) {
            throw new IllegalArgumentException("Informe o nome do atendente.");
        }
        if (dados.getNumeroGuiche() < 1 || dados.getNumeroGuiche() > 8) {
            throw new IllegalArgumentException("O número do guichê deve estar entre 1 e 8.");
        }

        Guiche guiche = guicheDAO.buscarPorNumero(dados.getNumeroGuiche());
        if (guiche == null) {
            throw new IllegalArgumentException("Guichê " + dados.getNumeroGuiche() + " não cadastrado.");
        }

        if (guiche.getTipoAtendimentoId() != dados.getTipoAtendimentoId()) {
            String servicoCorreto = guicheDAO.buscarNomeServico(guiche.getNumero());
            throw new IllegalArgumentException("O guichê " + guiche.getNumero()
                    + " atende exclusivamente: " + servicoCorreto + ".");
        }

        String nome = dados.getNomeAtendente().trim();
        guicheDAO.atualizarAtendente(guiche.getNumero(), nome);
        guiche.setAtendenteNome(nome);
        return guiche;
    }

    /** Fecha o guichê. Não permite sair com uma senha em andamento. */
    public void sair(int numeroGuiche) throws SQLException {
        Senha ativa = senhaDAO.buscarSenhaAtivaDoGuiche(numeroGuiche);
        if (ativa != null) {
            throw new IllegalStateException("Finalize ou marque como ausente a senha "
                    + ativa.getCodigoSenha() + " antes de sair.");
        }
        guicheDAO.atualizarAtendente(numeroGuiche, null);
    }

    // -----------------------------------------------------------------
    // Consulta do estado do guichê e da fila (RF05)
    // -----------------------------------------------------------------

    /**
     * Estado do guichê + fila. Usa UMA conexão para as 5 consultas: abrir
     * conexão com o banco remoto é a parte mais lenta de cada requisição.
     */
    public EstadoGuicheDTO obterEstado(int numeroGuiche) throws SQLException {
        try (Connection conn = ConnectionFactory.getConnection()) {
            Guiche guiche = guicheDAO.buscarPorNumero(conn, numeroGuiche);
            int tipo = guiche.getTipoAtendimentoId();

            String servico = guicheDAO.buscarNomeServico(conn, numeroGuiche);
            Senha ativa = senhaDAO.buscarSenhaAtivaDoGuiche(conn, numeroGuiche);
            List<Senha> aguardando = senhaDAO.listarAguardando(conn, tipo);
            int seguidas = senhaDAO.contarPrioritariasSeguidas(conn, tipo);

            int prioritarias = 0;
            List<SenhaItemDTO> fila = new ArrayList<>();
            for (Senha s : aguardando) {
                if (s.isPrioritaria()) {
                    prioritarias++;
                }
                fila.add(paraDTO(s));
            }

            return new EstadoGuicheDTO(
                    guiche.getNumero(),
                    guiche.getAtendenteNome(),
                    servico,
                    seguidas,
                    ativa == null ? null : paraDTO(ativa),
                    aguardando.size() - prioritarias,
                    prioritarias,
                    fila);
        }
    }

    // -----------------------------------------------------------------
    // Ações dos botões
    // -----------------------------------------------------------------

    /** Botão "Chamar próxima" (RF03). Retorna null se a fila está vazia. */
    public SenhaItemDTO chamarProxima(int numeroGuiche) throws SQLException {
        Senha chamada = filaService.chamarProxima(numeroGuiche);
        return chamada == null ? null : paraDTO(chamada);
    }

    /** Botão "Iniciar": CHAMADA -> EM ATENDIMENTO (RF04). */
    public String iniciarAtendimento(int numeroGuiche) throws SQLException {
        return mudarStatus(numeroGuiche, StatusSenha.EM_ATENDIMENTO);
    }

    /** Botão "Finalizar": EM ATENDIMENTO -> FINALIZADA (RF04). */
    public String finalizarAtendimento(int numeroGuiche) throws SQLException {
        return mudarStatus(numeroGuiche, StatusSenha.FINALIZADA);
    }

    /** Botão "Ausente": CHAMADA -> AUSENTE (RF04). */
    public String marcarAusente(int numeroGuiche) throws SQLException {
        return mudarStatus(numeroGuiche, StatusSenha.AUSENTE);
    }

    /**
     * Aplica uma transição de estado à senha em andamento no guichê.
     * Valida a transição no Java (enum StatusSenha) e de novo no banco
     * (UPDATE ... WHERE status = estado atual).
     *
     * @return o código da senha alterada
     */
    private String mudarStatus(int numeroGuiche, StatusSenha novo) throws SQLException {
        try (Connection conn = ConnectionFactory.getConnection()) {
            Senha senha = senhaDAO.buscarSenhaAtivaDoGuiche(conn, numeroGuiche);
            if (senha == null) {
                throw new IllegalStateException("Não há senha em andamento neste guichê.");
            }

            StatusSenha atual = StatusSenha.doBanco(senha.getStatus());
            if (!atual.podeIrPara(novo)) {
                throw new IllegalStateException("A senha " + senha.getCodigoSenha() + " está "
                        + atual.getValorBanco() + " e não pode passar para " + novo.getValorBanco() + ".");
            }

            if (!senhaDAO.atualizarStatus(conn, senha.getId(), atual, novo)) {
                throw new IllegalStateException("A senha mudou de estado. Atualize a tela e tente novamente.");
            }
            return senha.getCodigoSenha();
        }
    }

    // -----------------------------------------------------------------
    // Conversão Model -> DTO
    // -----------------------------------------------------------------

    private SenhaItemDTO paraDTO(Senha s) {
        return new SenhaItemDTO(
                s.getCodigoSenha(),
                s.isPrioritaria(),
                s.getStatus(),
                formatar(s.getEmissaoHorario()),
                formatar(s.getChamadaHorario()),
                formatar(s.getInicioHorario()));
    }

    private String formatar(Timestamp t) {
        return t == null ? null : t.toLocalDateTime().format(HORA);
    }
}
