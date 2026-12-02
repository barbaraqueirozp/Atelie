package com.example.ateli.api;

public class AteliePublicoResponse {

    private Integer idUsuario;
    private String nomeArtista;
    private String nomeAtelie;
    private String especialidade;
    private String cidade;
    private String estado;
    private boolean aceitaVisitas;

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public String getNomeArtista() {
        return nomeArtista;
    }

    public String getNomeAtelie() {
        return nomeAtelie;
    }

    public String getEspecialidade() {
        return especialidade;
    }

    public String getCidade() {
        return cidade;
    }

    public String getEstado() {
        return estado;
    }

    public boolean isAceitaVisitas() {
        return aceitaVisitas;
    }
}