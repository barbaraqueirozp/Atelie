package com.example.ateli;

public class Conversa {

    private int idConversa;
    private int idOutroUsuario;
    private String nomeOutroUsuario;
    private String tipoConta;
    private String ultimaMensagem;
    private String dataUltimaMensagem;
    private int naoLidas;

    public int getIdConversa() {
        return idConversa;
    }

    public int getIdOutroUsuario() {
        return idOutroUsuario;
    }

    public String getNomeOutroUsuario() {
        return nomeOutroUsuario;
    }

    public String getTipoConta() {
        return tipoConta;
    }

    public String getUltimaMensagem() {
        return ultimaMensagem;
    }

    public String getDataUltimaMensagem() {
        return dataUltimaMensagem;
    }

    public int getNaoLidas() {
        return naoLidas;
    }
}