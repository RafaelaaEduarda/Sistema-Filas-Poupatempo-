package service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

import dao.GuicheDAO;
import dao.SenhaDAO;
import database.ConnectionFactory;
import model.Guiche;
import model.Senha;

/**
 * Determinação e chamada da próxima senha (RF03, RF07, RNF03, RNF06).
 *
 * Todo o algoritmo roda aqui, no servidor. A interface do atendente apenas
 * dispara a ação; o guichê vem da sessão e a senha é escolhida por este código.
 */
public class FilaService {

    /** Máximo de prioritárias seguidas antes de chamar obrigatoriamente uma normal (RF07). */
    public static final int MAX_PRIORITARIAS_SEGUIDAS = 2;

    /** Quantas vezes tentar de novo se outra transação "roubar" a senha escolhida. */
    private static final int MAX_TENTATIVAS = 3;

    /**
     * Uma trava (lock) Java por tipo de atendimento. Dois guichês do mesmo
     * serviço passam por aqui um de cada vez; guichês de serviços diferentes
     * não se bloqueiam. É static para ser compartilhada por todas as
     * requisições (threads) do servidor.
     */
    private static final Map<Integer, ReentrantLock> TRAVAS_POR_TIPO = new ConcurrentHashMap<>();

    public enum Escolha {
        PRIORITARIA, NORMAL, NENHUMA
    }

    private final GuicheDAO guicheDAO = new GuicheDAO();
    private final SenhaDAO senhaDAO = new SenhaDAO();

    /**
     * Regra de alternância (RF07), isolada em um método puro para ficar fácil
     * de ler e testar:
     *  - Se há prioritária e o guichê ainda não chamou 2 seguidas -> prioritária.
     *  - Se já chamou 2 seguidas e há normal aguardando             -> normal.
     *  - Se só há um tipo aguardando                                -> chama esse tipo.
     */
    public static Escolha decidirProxima(int contadorPrio, boolean temPrioritaria, boolean temNormal) {
        if (temPrioritaria && (contadorPrio < MAX_PRIORITARIAS_SEGUIDAS || !temNormal)) {
            return Escolha.PRIORITARIA;
        }
        if (temNormal) {
            return Escolha.NORMAL;
        }
        return Escolha.NENHUMA;
    }

    /** Novo valor do contador depois da chamada. */
    public static int novoContador(int contadorPrio, Escolha escolha) {
        if (escolha == Escolha.PRIORITARIA) {
            return Math.min(contadorPrio + 1, MAX_PRIORITARIAS_SEGUIDAS);
        }
        if (escolha == Escolha.NORMAL) {
            return 0;
        }
        return contadorPrio;
    }

    /**
     * Chama a próxima senha para o guichê informado.
     *
     * @return a senha chamada, ou null se não houver ninguém aguardando.
     * @throws IllegalStateException se o guichê ainda tem uma senha em andamento.
     */
    public Senha chamarProxima(int numeroGuiche) throws SQLException {
        Guiche guiche = guicheDAO.buscarPorNumero(numeroGuiche);
        if (guiche == null) {
            throw new IllegalArgumentException("Guichê " + numeroGuiche + " não existe.");
        }

        // 1ª trava: Java (uma por serviço)
        ReentrantLock trava = TRAVAS_POR_TIPO.computeIfAbsent(
                guiche.getTipoAtendimentoId(), id -> new ReentrantLock());
        trava.lock();
        try {
            for (int tentativa = 1; tentativa <= MAX_TENTATIVAS; tentativa++) {
                Senha chamada = tentarChamar(numeroGuiche);
                if (chamada != SENHA_ROUBADA) {
                    return chamada;
                }
            }
            throw new IllegalStateException("Não foi possível chamar a senha agora. Tente novamente.");
        } finally {
            trava.unlock();
        }
    }

    // Marcador interno: a senha escolhida foi chamada por outra transação
    private static final Senha SENHA_ROUBADA = new Senha();

    /** Uma tentativa completa dentro de UMA transação do banco. */
    private Senha tentarChamar(int numeroGuiche) throws SQLException {
        try (Connection conn = ConnectionFactory.getConnection()) {
            conn.setAutoCommit(false); // abre a transação
            try {
                // 2ª trava: banco. Bloqueia a linha do guichê (FOR UPDATE)
                Guiche guiche = guicheDAO.buscarParaAtualizacao(conn, numeroGuiche);

                Senha emAndamento = senhaDAO.buscarSenhaAtivaDoGuiche(conn, numeroGuiche);
                if (emAndamento != null) {
                    throw new IllegalStateException("Finalize ou marque como ausente a senha "
                            + emAndamento.getCodigoSenha() + " antes de chamar a próxima.");
                }

                int tipo = guiche.getTipoAtendimentoId();
                int contador = guiche.getContadorPrio();

                // Bloqueia (FOR UPDATE) a primeira senha de cada fila do serviço
                Senha prio = senhaDAO.buscarProximaAguardando(conn, tipo, true);
                Senha normal = senhaDAO.buscarProximaAguardando(conn, tipo, false);

                Escolha escolha = decidirProxima(contador, prio != null, normal != null);
                if (escolha == Escolha.NENHUMA) {
                    conn.rollback();
                    return null;
                }

                Senha escolhida = (escolha == Escolha.PRIORITARIA) ? prio : normal;

                // 3ª trava: UPDATE condicional (só muda se ainda estiver AGUARDANDO)
                if (!senhaDAO.marcarComoChamada(conn, escolhida.getId(), numeroGuiche)) {
                    conn.rollback();
                    return SENHA_ROUBADA;
                }

                guicheDAO.atualizarContador(conn, numeroGuiche, novoContador(contador, escolha));

                conn.commit(); // libera as travas do banco
                escolhida.setStatus("CHAMADA");
                escolhida.setGuicheNumero(numeroGuiche);
                return escolhida;

            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }
}
