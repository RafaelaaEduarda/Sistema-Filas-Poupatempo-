package dto;

import java.util.List;

public class PainelDTO {
    private ChamadaItemDTO senhaAtual;
    private List<ChamadaItemDTO> historico;

    public PainelDTO(ChamadaItemDTO senhaAtual, List<ChamadaItemDTO> historico) {
        this.senhaAtual = senhaAtual;
        this.historico = historico;
    }

    public ChamadaItemDTO getSenhaAtual() {
        return senhaAtual;
    }

    public List<ChamadaItemDTO> getHistorico() {
        return historico;
    }

    // Classe interna para representar cada linha do painel
    public static class ChamadaItemDTO {
        private String codigoSenha;
        private int guicheNumero;
        private String tipoAtendimento;
        private boolean prioritaria;
        private String status;

        public ChamadaItemDTO(String codigoSenha, int guicheNumero, String tipoAtendimento, boolean prioritaria,
                String status) {
            this.codigoSenha = codigoSenha;
            this.guicheNumero = guicheNumero;
            this.tipoAtendimento = tipoAtendimento;
            this.prioritaria = prioritaria;
            this.status = status;
        }

        public String getCodigoSenha() {
            return codigoSenha;
        }

        public int getGuicheNumero() {
            return guicheNumero;
        }

        public String getTipoAtendimento() {
            return tipoAtendimento;
        }

        public boolean isPrioritaria() {
            return prioritaria;
        }

        public String getStatus() {
            return status;
        }
    }
}
