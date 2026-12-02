package atelie_api.dto;

public record VisitaResponse(
        Integer idVisita,
        Integer idAtelie,
        Integer idArtista,
        Integer idVisitante,
        String nomeVisitante,
        String nomeAtelie,
        String dataHora,
        String status,
        String endereco
) {

    public VisitaResponse(
            Integer idVisita,
            Integer idAtelie,
            Integer idArtista,
            Integer idVisitante,
            String nomeVisitante,
            String nomeAtelie,
            String dataHora,
            String status
    ) {
        this(
                idVisita,
                idAtelie,
                idArtista,
                idVisitante,
                nomeVisitante,
                nomeAtelie,
                dataHora,
                status,
                null
        );
    }
}