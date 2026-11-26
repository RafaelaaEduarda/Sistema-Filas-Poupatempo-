package model;

import java.sql.Timestamp;

public class Senha {
    private int id;
    private String codigoSenha;
    private int tipoAtendimentoId;
    private boolean prioritaria;
    private String status;
    private Integer guicheNumero;
    private Timestamp emissaoHorario;
    private Timestamp chamadaHorario;
    private Timestamp inicioHorario;
    private Timestamp terminoHorario;

    public Senha() {
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCodigoSenha() {
        return codigoSenha;
    }

    public void setCodigoSenha(String codigoSenha) {
        this.codigoSenha = codigoSenha;
    }

    public int getTipoAtendimentoId() {
        return tipoAtendimentoId;
    }

    public void setTipoAtendimentoId(int tipoAtendimentoId) {
        this.tipoAtendimentoId = tipoAtendimentoId;
    }

    public boolean isPrioritaria() {
        return prioritaria;
    }

    public void setPrioritaria(boolean prioritaria) {
        this.prioritaria = prioritaria;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getGuicheNumero() {
        return guicheNumero;
    }

    public void setGuicheNumero(Integer guicheNumero) {
        this.guicheNumero = guicheNumero;
    }

    public Timestamp getEmissaoHorario() {
        return emissaoHorario;
    }

    public void setEmissaoHorario(Timestamp emissaoHorario) {
        this.emissaoHorario = emissaoHorario;
    }

    public Timestamp getChamadaHorario() {
        return chamadaHorario;
    }

    public void setChamadaHorario(Timestamp chamadaHorario) {
        this.chamadaHorario = chamadaHorario;
    }

    public Timestamp getInicioHorario() {
        return inicioHorario;
    }

    public void setInicioHorario(Timestamp inicioHorario) {
        this.inicioHorario = inicioHorario;
    }

    public Timestamp getTerminoHorario() {
        return terminoHorario;
    }

    public void setTerminoHorario(Timestamp terminoHorario) {
        this.terminoHorario = terminoHorario;
    }
}
