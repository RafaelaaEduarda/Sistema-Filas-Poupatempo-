package model;

public class Guiche {
    private int numero;
    private String atendenteNome;
    private int tipoAtendimentoId;
    private int contadorPrio;

    public Guiche() { }

    public Guiche(int numero, String atendenteNome, int tipoAtendimentoId, int contadorPrio) {
        this.numero = numero;
        this.atendenteNome = atendenteNome;
        this.tipoAtendimentoId = tipoAtendimentoId;
        this.contadorPrio = contadorPrio;
    }

    public int getNumero() {
        return numero;
    }

    public void setNumero(int numero) {
        this.numero = numero;
    }

    public String getAtendenteNome() {
        return atendenteNome;
    }

    public void setAtendenteNome(String atendenteNome) {
        this.atendenteNome = atendenteNome;
    }

    public int getTipoAtendimentoId() {
        return tipoAtendimentoId;
    }

    public void setTipoAtendimentoId(int tipoAtendimentoId) {
        this.tipoAtendimentoId = tipoAtendimentoId;
    }

    public int getContadorPrio() {
        return contadorPrio;
    }

    public void setContadorPrio(int contadorPrio) {
        this.contadorPrio = contadorPrio;
    }
}
