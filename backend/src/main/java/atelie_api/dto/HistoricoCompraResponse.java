package atelie_api.dto;

import java.math.BigDecimal;

public record HistoricoCompraResponse(
        Integer idTransacao,
        Integer idObra,
        Integer idVendedor,
        String tituloObra,
        String nomeArtista,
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
) {}
