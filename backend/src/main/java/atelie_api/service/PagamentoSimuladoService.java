
package atelie_api.service;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;

@Service
public class PagamentoSimuladoService {

    public boolean aprovarPagamento(BigDecimal valor) {

        if (valor == null || valor.signum() <= 0) {
            throw new IllegalArgumentException(
                "Valor de pagamento invalido."
            );
        }

        // Pagamento exclusivamente simulado.
        // Nenhuma cobranca financeira e realizada.
        return true;
    }

}
