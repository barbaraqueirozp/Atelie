
package com.example.ateli.api;

import java.math.BigDecimal;

public class CompraResponse {

    private int idTransacao;
    private int idObra;
    private int idComprador;
    private int idVendedor;

    private String tituloObra;
    private BigDecimal valor;
    private String status;
    private String formaPagamento;

    private boolean pagamentoSimulado;

    private String tipoRecebimento;
    private String enderecoCompleto;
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

    public int getIdVendedor() {
        return idVendedor;
    }

    public String getTituloObra() {
        return tituloObra;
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

    public String getDataTransacao() {
        return dataTransacao;
    }

    public String getDataFinalizacao() {
        return dataFinalizacao;
    }
}
