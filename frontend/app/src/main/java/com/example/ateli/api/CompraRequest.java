
package com.example.ateli.api;

import java.math.BigDecimal;

public class CompraRequest {

    private final int idObra;
    private final String tipoRecebimento;
    private final String enderecoCompleto;
    private final String pontoReferencia;
    private final BigDecimal valorEsperado;

    public CompraRequest(
            int idObra,
            String tipoRecebimento,
            String enderecoCompleto,
            String pontoReferencia,
            BigDecimal valorEsperado
    ) {
        this.idObra = idObra;
        this.tipoRecebimento = tipoRecebimento;
        this.enderecoCompleto = enderecoCompleto;
        this.pontoReferencia = pontoReferencia;
        this.valorEsperado = valorEsperado;
    }
}
