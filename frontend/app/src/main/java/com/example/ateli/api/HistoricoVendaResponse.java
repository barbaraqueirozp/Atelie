package com.example.ateli.api;

import java.math.BigDecimal;

public class HistoricoVendaResponse {

    private int idTransacao;
    private int idObra;
    private int idComprador;

    private String tituloObra;
    private String nomeComprador;
    private String imagemCapa;

    private BigDecimal valor;

    private String status;
    private String formaPagamento;
    private boolean pagamentoSimulado;

    private String tipoRecebimento;
    private String enderecoCompleto;
    private String pontoReferencia;

    private String dataTransacao;
    private String dataFinalizacao;

    public int getIdTransacao() {
        return idTransacao;
    }

    public int getIdObra() {
        return idObra;
    }

    public int getIdComprador() {
        return idComprador;
    }

    public String getTituloObra() {
        return tituloObra;
    }

    public String getNomeComprador() {
        return nomeComprador;
    }

    public String getImagemCapa() {
        return imagemCapa;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public String getStatus() {
        return status;
    }

    public String getFormaPagamento() {
        return formaPagamento;
    }

    public boolean isPagamentoSimulado() {
        return pagamentoSimulado;
    }

    public String getTipoRecebimento() {
        return tipoRecebimento;
    }

    public String getEnderecoCompleto() {
        return enderecoCompleto;
    }

    public String getPontoReferencia() {
        return pontoReferencia;
    }

    public String getDataTransacao() {
        return dataTransacao;
    }

    public String getDataFinalizacao() {
        return dataFinalizacao;
    }
}