package dto;

public final class EmissaoDTO {
    private EmissaoDTO() {
    }

    public static class SolicitacaoSenhaDTO {
        private Integer tipoAtendimentoId;
        private Boolean prioritaria;

        public Integer getTipoAtendimentoId() {
            return tipoAtendimentoId;
        }

        public Boolean getPrioritaria() {
            return prioritaria;
        }
    }

    public static class TipoAtendimentoDTO {
        private final int id;
        private final String nome;

        public TipoAtendimentoDTO(int id, String nome) {
            this.id = id;
            this.nome = nome;
        }

        public int getId() {
            return id;
        }

        public String getNome() {
            return nome;
        }
    }

    public static class SenhaEmitidaDTO {
        private final String codigo;
        private final String tipoAtendimento;
        private final boolean prioritaria;
        private final String status;
        private final String horario;
        private final int pessoasNaFrente;
        private final Integer tempoEstimadoMinutos;

        public SenhaEmitidaDTO(
                String codigo,
                String tipoAtendimento,
                boolean prioritaria,
                String status,
                String horario,
                int pessoasNaFrente,
                Integer tempoEstimadoMinutos) {
            this.codigo = codigo;
            this.tipoAtendimento = tipoAtendimento;
            this.prioritaria = prioritaria;
            this.status = status;
            this.horario = horario;
            this.pessoasNaFrente = pessoasNaFrente;
            this.tempoEstimadoMinutos = tempoEstimadoMinutos;
        }

        public String getCodigo() {
            return codigo;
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

        public String getHorario() {
            return horario;
        }

        public int getPessoasNaFrente() {
            return pessoasNaFrente;
        }

        public Integer getTempoEstimadoMinutos() {
            return tempoEstimadoMinutos;
        }
    }
}
