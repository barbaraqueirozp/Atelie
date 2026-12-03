package atelie_api.controller;

import atelie_api.service.NotificacaoService;
import org.springframework.transaction.annotation.Transactional;


import atelie_api.dto.VisitaResponse;
import atelie_api.repository.UsuarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.sql.Timestamp;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/minhas-visitas")
public class MinhasVisitasController {

    private final JdbcTemplate jdbc;
    private final UsuarioRepository usuarios;
    private final NotificacaoService notificacaoService;

    public MinhasVisitasController(
            JdbcTemplate jdbc,
            UsuarioRepository usuarios,
            NotificacaoService notificacaoService
    ) {
        this.jdbc = jdbc;
        this.usuarios = usuarios;
        this.notificacaoService = notificacaoService;
    }

    @GetMapping
    public List<VisitaResponse> listarMinhasVisitas(
            @AuthenticationPrincipal Jwt jwt
    ) {

        if (jwt == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Autenticação necessária"
            );
        }

        Integer idVisitante;

        try {
            idVisitante = Integer.valueOf(jwt.getSubject());
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Identidade inválida"
            );
        }

        var visitante = usuarios.findById(idVisitante)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuário não encontrado"
                ));

        if (!"ativo".equals(visitante.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Conta indisponível"
            );
        }

        return jdbc.query("""
                SELECT v.id_visita,
                       v.id_atelie,
                       a.id_usuario AS id_artista,
                       v.id_visitante,
                       u.nome_completo AS nome_visitante,
                       a.nome AS nome_atelie,
                       v.data_hora,
v.status,
CASE
    WHEN v.status = 'confirmada' THEN
        NULLIF(CONCAT_WS(', ',
            NULLIF(TRIM(a.logradouro), ''),
            NULLIF(TRIM(a.numero), ''),
            NULLIF(TRIM(a.complemento), ''),
            NULLIF(TRIM(a.bairro), ''),
            NULLIF(TRIM(a.cidade), ''),
            NULLIF(TRIM(a.estado), ''),
            NULLIF(TRIM(a.cep), '')
        ), '')
    ELSE NULL
END AS endereco
FROM public.visita v
                JOIN public.atelie a
                    ON a.id_atelie = v.id_atelie
                JOIN public.usuario u
                    ON u.id_usuario = v.id_visitante
                WHERE v.id_visitante = ?
                ORDER BY v.data_hora DESC
                """,
                (rs, n) -> new VisitaResponse(
                        rs.getInt("id_visita"),
                        rs.getInt("id_atelie"),
                        rs.getInt("id_artista"),
                        rs.getInt("id_visitante"),
                        rs.getString("nome_visitante"),
                        rs.getString("nome_atelie"),
                        rs.getTimestamp("data_hora")
                                .toLocalDateTime().toString(),
                        rs.getString("status"),
rs.getString("endereco")
                ),
                idVisitante
        );
    }
    @Transactional
    @PatchMapping("/{idVisita}/cancelar")
public java.util.Map<String, Object> cancelarVisita(
        @PathVariable Integer idVisita,
        @AuthenticationPrincipal Jwt jwt
) {

    if (jwt == null) {
        throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Autenticação necessária"
        );
    }

    Integer idVisitante;

    try {
        idVisitante = Integer.valueOf(jwt.getSubject());
    } catch (NumberFormatException e) {
        throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Identidade inválida"
        );
    }

    var visitante = usuarios.findById(idVisitante)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não encontrado"
            ));

    if (!"ativo".equals(visitante.getStatus())) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Conta indisponível"
        );
    }

    int alteradas = jdbc.update("""
            UPDATE public.visita
            SET status = 'cancelada'
            WHERE id_visita = ?
              AND id_visitante = ?
              AND status IN ('pendente', 'confirmada')
              AND data_hora > ?
            """,
            idVisita,
            idVisitante,
            Timestamp.valueOf(LocalDateTime.now())
    );

    if (alteradas == 0) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Esta visita não pode ser cancelada"
        );
    }

    Integer idArtista = jdbc.queryForObject("""
            SELECT a.id_usuario
            FROM public.visita v
            JOIN public.atelie a
                ON a.id_atelie = v.id_atelie
            WHERE v.id_visita = ?
            """, Integer.class, idVisita);

    notificacaoService.criar(
            idArtista,
            "VISITA_CANCELADA",
            "Visita cancelada",
            visitante.getNomeCompleto()
                    + " cancelou uma visita ao seu ateliê.",
            idVisita
    );

    return java.util.Map.of(
            "idVisita", idVisita,
            "status", "cancelada"
    );
}
}