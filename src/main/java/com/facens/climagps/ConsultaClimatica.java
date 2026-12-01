package com.facens.climagps;

// so guarda os dados
public class ConsultaClimatica {

    private String id;
    private String dataHora;
    private double latitude;
    private double longitude;
    private double temperatura;
    private double sensacaoTermica;
    private String condicao;
    private double vento;
    private String observacao;
    private boolean favorito;

    public ConsultaClimatica() {
    }

    public ConsultaClimatica(String id, String dataHora, double latitude, double longitude,
                             double temperatura, double sensacaoTermica, String condicao,
                             double vento, String observacao, boolean favorito) {
        this.id = id;
        this.dataHora = dataHora;
        this.latitude = latitude;
        this.longitude = longitude;
        this.temperatura = temperatura;
        this.sensacaoTermica = sensacaoTermica;
        this.condicao = condicao;
        this.vento = vento;
        this.observacao = observacao;
        this.favorito = favorito;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDataHora() {
        return dataHora;
    }

    public void setDataHora(String dataHora) {
        this.dataHora = dataHora;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public double getTemperatura() {
        return temperatura;
    }

    public void setTemperatura(double temperatura) {
        this.temperatura = temperatura;
    }

    public double getSensacaoTermica() {
        return sensacaoTermica;
    }

    public void setSensacaoTermica(double sensacaoTermica) {
        this.sensacaoTermica = sensacaoTermica;
    }

    public String getCondicao() {
        return condicao;
    }

    public void setCondicao(String condicao) {
        this.condicao = condicao;
    }

    public double getVento() {
        return vento;
    }

    public void setVento(double vento) {
        this.vento = vento;
    }

    public String getObservacao() {
        return observacao;
    }

    public void setObservacao(String observacao) {
        this.observacao = observacao;
    }

    public boolean isFavorito() {
        return favorito;
    }

    public void setFavorito(boolean favorito) {
        this.favorito = favorito;
    }
}
