
package atelie_api.dto;

import java.math.BigDecimal;

public record CompraResponse(
    Integer idTransacao,
    Integer idObra,
    Integer idComprador,
    Integer idVendedor,
    String tituloObra,
    BigDecimal valor,
    String status,
    String formaPagamento,
    boolean pagamentoSimulado,
    String tipoRecebimento,
    String enderecoCompleto,
    String dataTransacao,
    String dataFinalizacao
) {
}
