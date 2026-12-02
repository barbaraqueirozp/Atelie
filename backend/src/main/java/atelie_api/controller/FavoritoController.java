
package atelie_api.controller;

import atelie_api.model.ObraDisponivel;
import atelie_api.repository.ObraDisponivelRepository;
import atelie_api.repository.UsuarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Objects;

@RestController
@RequestMapping("/favoritos")
public class FavoritoController {

    private final JdbcTemplate jdbc;
    private final UsuarioRepository usuarios;
    private final ObraDisponivelRepository obras;

    public FavoritoController(
            JdbcTemplate jdbc,
            UsuarioRepository usuarios,
            ObraDisponivelRepository obras
    ) {
        this.jdbc = jdbc;
        this.usuarios = usuarios;
        this.obras = obras;
    }

    // Identifica e valida o usuário autenticado
    private Integer validarUsuario(Jwt jwt) {

        if (jwt == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Autenticação necessária"
            );
        }

        Integer idUsuario;

        try {
            idUsuario = Integer.valueOf(jwt.getSubject());
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Identidade inválida"
            );
        }

        var usuario = usuarios.findById(idUsuario)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuário não encontrado"
                ));

        if (!"ativo".equals(usuario.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Conta indisponível"
            );
        }

        return idUsuario;
    }

    // GET /favoritos
    @GetMapping
    public List<ObraDisponivel> listarFavoritos(
            @AuthenticationPrincipal Jwt jwt
    ) {

        Integer idUsuario = validarUsuario(jwt);

        List<Integer> ids = jdbc.queryForList("""
                SELECT id_obra
                FROM public.favorito
                WHERE id_usuario = ?
                ORDER BY data_criacao DESC, id_obra DESC
                """,
                Integer.class,
                idUsuario
        );

        Map<Integer, ObraDisponivel> obrasPorId = new HashMap<>();

        obras.findAllById(ids).forEach(
                obra -> obrasPorId.put(obra.getIdObra(), obra)
        );

        return ids.stream()
                .map(obrasPorId::get)
                .filter(Objects::nonNull)
                .toList();
    }

    // PUT /favoritos/{idObra}
    @PutMapping("/{idObra}")
    public Map<String, Object> adicionarFavorito(
            @PathVariable Integer idObra,
            @AuthenticationPrincipal Jwt jwt
    ) {

        Integer idUsuario = validarUsuario(jwt);

        if (!obras.existsById(idObra)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Obra não encontrada ou indisponível"
            );
        }

        jdbc.update("""
                INSERT INTO public.favorito (
                    id_usuario,
                    id_obra
                )
                VALUES (?, ?)
                ON CONFLICT (id_usuario, id_obra)
                DO NOTHING
                """,
                idUsuario,
                idObra
        );

        return Map.of(
                "idObra", idObra,
                "favorito", true
        );
    }

    // DELETE /favoritos/{idObra}
    @DeleteMapping("/{idObra}")
    public Map<String, Object> removerFavorito(
            @PathVariable Integer idObra,
            @AuthenticationPrincipal Jwt jwt
    ) {

        Integer idUsuario = validarUsuario(jwt);

        jdbc.update("""
                DELETE FROM public.favorito
                WHERE id_usuario = ?
                  AND id_obra = ?
                """,
                idUsuario,
                idObra
        );

        return Map.of(
                "idObra", idObra,
                "favorito", false
        );
    }
}
