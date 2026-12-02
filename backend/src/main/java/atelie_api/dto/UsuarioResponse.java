package atelie_api.dto;

import atelie_api.model.Usuario;

public record UsuarioResponse(
        Integer idUsuario,
        String nomeCompleto,
        String email,
        String cidade,
        String estado,
        String tipoConta,
        boolean temAtelie,
        String token
) {

    public static UsuarioResponse de(
            Usuario u,
            boolean temAtelie
    ) {
        return de(u, temAtelie, null);
    }

    public static UsuarioResponse de(
            Usuario u,
            boolean temAtelie,
            String token
    ) {
        return new UsuarioResponse(
                u.getIdUsuario(),
                u.getNomeCompleto(),
                u.getEmail(),
                u.getCidade(),
                u.getEstado(),
                u.getTipoConta(),
                temAtelie,
                token
        );
    }
}