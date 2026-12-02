package com.example.ateli.api;

public class VisitaResponse {

    public int idVisita;
    public int idAtelie;
    public int idArtista;
    public int idVisitante;

    public String nomeVisitante;
    public String nomeAtelie;
    public String dataHora;
    public String status;

    public String endereco;

    public int getIdVisita() {
        return idVisita;
    }

    public int getIdAtelie() {
        return idAtelie;
    }

    public int getIdArtista() {
        return idArtista;
    }

    public int getIdVisitante() {
        return idVisitante;
    }

    public String getNomeVisitante() {
        return nomeVisitante;
    }

    public String getNomeAtelie() {
        return nomeAtelie;
    }

    public String getDataHora() {
        return dataHora;
    }

    public String getStatus() {
        return status;
    }
    public String getEndereco() {
        return endereco;
    }
}