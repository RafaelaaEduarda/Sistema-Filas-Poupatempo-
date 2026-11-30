package dto;

import java.util.List;

/**
 * DTOs trocados entre a interface do Atendente (Vue.js) e o servidor.
 * Segue o mesmo padrão do PainelDTO: classes internas estáticas.
 */
public class AtendenteDTO {

    /** JSON recebido no login do guichê (REG04-RF). */
    public static class LoginDTO {
        private String nomeAtendente;
        private int numeroGuiche;
        private int tipoAtendimentoId;

        public String getNomeAtendente() {
            return nomeAtendente;
        }

        public int getNumeroGuiche() {
            return numeroGuiche;
        }

        public int getTipoAtendimentoId() {
            return tipoAtendimentoId;
        }
    }

    /** Uma senha exibida na tela do atendente (senha atual ou item da fila). */
    public static class SenhaItemDTO {
        private String codigoSenha;
        private boolean prioritaria;
        private String status;
        private String emissaoHorario;  // formatado HH:mm:ss
        private String chamadaHorario;
        private String inicioHorario;

        public SenhaItemDTO(String codigoSenha, boolean prioritaria, String status,
                String emissaoHorario, String chamadaHorario, String inicioHorario) {
            this.codigoSenha = codigoSenha;
            this.prioritaria = prioritaria;
            this.status = status;
            this.emissaoHorario = emissaoHorario;
            this.chamadaHorario = chamadaHorario;
            this.inicioHorario = inicioHorario;
        }

        public String getCodigoSenha() {
            return codigoSenha;
        }

        public boolean isPrioritaria() {
            return prioritaria;
        }

        public String getStatus() {
            return status;
        }

        public String getEmissaoHorario() {
            return emissaoHorario;
        }

        public String getChamadaHorario() {
            return chamadaHorario;
        }

        public String getInicioHorario() {
            return inicioHorario;
        }
    }

    /** Estado completo do guichê, consultado periodicamente via AJAX (RF05). */
    public static class EstadoGuicheDTO {
        private int numeroGuiche;
        private String nomeAtendente;
        private String tipoAtendimento;
        private int contadorPrio;            // prioritárias seguidas do SERVIÇO (0, 1 ou 2)
        private SenhaItemDTO senhaAtual;     // null se o guichê está livre
        private int totalNormais;            // aguardando na fila normal
        private int totalPrioritarias;       // aguardando na fila prioritária
        private List<SenhaItemDTO> fila;     // senhas aguardando, em ordem de emissão

        public EstadoGuicheDTO(int numeroGuiche, String nomeAtendente, String tipoAtendimento,
                int contadorPrio, SenhaItemDTO senhaAtual, int totalNormais,
                int totalPrioritarias, List<SenhaItemDTO> fila) {
            this.numeroGuiche = numeroGuiche;
            this.nomeAtendente = nomeAtendente;
            this.tipoAtendimento = tipoAtendimento;
            this.contadorPrio = contadorPrio;
            this.senhaAtual = senhaAtual;
            this.totalNormais = totalNormais;
            this.totalPrioritarias = totalPrioritarias;
            this.fila = fila;
        }

        public int getNumeroGuiche() {
            return numeroGuiche;
        }

        public String getNomeAtendente() {
            return nomeAtendente;
        }

        public String getTipoAtendimento() {
            return tipoAtendimento;
        }

        public int getContadorPrio() {
            return contadorPrio;
        }

        public SenhaItemDTO getSenhaAtual() {
            return senhaAtual;
        }

        public int getTotalNormais() {
            return totalNormais;
        }

        public int getTotalPrioritarias() {
            return totalPrioritarias;
        }

        public List<SenhaItemDTO> getFila() {
            return fila;
        }
    }

    /** Linha da tabela de referência de guichês exibida no login. */
    public static class GuicheItemDTO {
        private int numero;
        private int tipoAtendimentoId;
        private String servico;
        private String atendenteNome;  // null = guichê livre

        public GuicheItemDTO(int numero, int tipoAtendimentoId, String servico, String atendenteNome) {
            this.numero = numero;
            this.tipoAtendimentoId = tipoAtendimentoId;
            this.servico = servico;
            this.atendenteNome = atendenteNome;
        }

        public int getNumero() {
            return numero;
        }

        public int getTipoAtendimentoId() {
            return tipoAtendimentoId;
        }

        public String getServico() {
            return servico;
        }

        public String getAtendenteNome() {
            return atendenteNome;
        }
    }
}
