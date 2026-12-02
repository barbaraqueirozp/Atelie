package atelie_api.dto;

public record AteliePublicoResponse(
        Integer idUsuario,
        String nomeArtista,
        String nomeAtelie,
        String especialidade,
        String cidade,
        String estado,
        boolean aceitaVisitas
) {
}