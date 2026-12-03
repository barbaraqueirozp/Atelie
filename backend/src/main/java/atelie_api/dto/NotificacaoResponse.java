
package atelie_api.dto;

public record NotificacaoResponse(
        Integer idNotificacao,
        String tipo,
        String titulo,
        String mensagem,
        Integer idReferencia,
        boolean lida,
        String dataCriacao,
        String dataLeitura
) {
}
