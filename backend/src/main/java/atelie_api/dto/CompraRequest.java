
package atelie_api.dto;

import java.math.BigDecimal;

public record CompraRequest(
        Integer idObra,
        String tipoRecebimento,
        String enderecoCompleto,
        String pontoReferencia,
        BigDecimal valorEsperado
) {
}
