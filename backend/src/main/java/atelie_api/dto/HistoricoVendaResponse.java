package atelie_api.dto;

import java.math.BigDecimal;

public record HistoricoVendaResponse(

        Integer idTransacao,
        Integer idObra,
        Integer idComprador,

        String tituloObra,
        String nomeComprador,
        String imagemCapa,

        BigDecimal valor,

        String status,
        String formaPagamento,
        boolean pagamentoSimulado,

        String tipoRecebimento,
        String enderecoCompleto,
        String pontoReferencia,

        String dataTransacao,
        String dataFinalizacao

) {
}