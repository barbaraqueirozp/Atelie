
package com.example.ateli.api;

public class NotificacaoResponse {

    public int idNotificacao;
    public String tipo;
    public String titulo;
    public String mensagem;
    public Integer idReferencia;
    public boolean lida;
    public String dataCriacao;
    public String dataLeitura;

    public int getIdNotificacao() {
        return idNotificacao;
    }

    public String getTipo() {
        return tipo;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getMensagem() {
        return mensagem;
    }

    public Integer getIdReferencia() {
        return idReferencia;
    }

    public boolean isLida() {
        return lida;
    }

    public String getDataCriacao() {
        return dataCriacao;
    }

    public String getDataLeitura() {
        return dataLeitura;
    }
}
