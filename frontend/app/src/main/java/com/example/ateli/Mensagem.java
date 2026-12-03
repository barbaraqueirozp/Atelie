package com.example.ateli;

public class Mensagem {

    private int idMensagem;
    private int idConversa;
    private int idRemetente;
    private String nomeRemetente;
    private String texto;
    private String dataEnvio;
    private boolean lida;
    private String dataLeitura;

    public int getIdMensagem() {
        return idMensagem;
    }

    public int getIdConversa() {
        return idConversa;
    }

    public int getIdRemetente() {
        return idRemetente;
    }

    public String getNomeRemetente() {
        return nomeRemetente;
    }

    public String getTexto() {
        return texto;
    }

    public String getDataEnvio() {
        return dataEnvio;
    }

    public boolean isLida() {
        return lida;
    }

    public String getDataLeitura() {
        return dataLeitura;
    }
}