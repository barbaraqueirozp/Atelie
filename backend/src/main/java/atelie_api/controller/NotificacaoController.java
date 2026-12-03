
package atelie_api.controller;

import java.sql.Timestamp;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import atelie_api.dto.NotificacaoResponse;
import atelie_api.model.Usuario;
import atelie_api.repository.UsuarioRepository;

@RestController
@RequestMapping("/notificacoes")
public class NotificacaoController {

    private final JdbcTemplate jdbc;
    private final UsuarioRepository usuarios;

    public NotificacaoController(
            JdbcTemplate jdbc,
            UsuarioRepository usuarios
    ) {
        this.jdbc = jdbc;
        this.usuarios = usuarios;
    }

    // LISTAR NOTIFICACOES

    @GetMapping
    public List<NotificacaoResponse> listar(
            @AuthenticationPrincipal Jwt jwt
    ) {

        Integer idUsuario = validarUsuario(jwt);

        return jdbc.query("""
            SELECT
                id_notificacao,
                tipo,
                titulo,
                mensagem,
                id_referencia,
                lida,
                data_criacao,
                data_leitura
            FROM public.notificacao
            WHERE id_usuario = ?
            ORDER BY data_criacao DESC,
                     id_notificacao DESC
            """,
            (rs, rowNum) -> new NotificacaoResponse(
                rs.getInt("id_notificacao"),
                rs.getString("tipo"),
                rs.getString("titulo"),
                rs.getString("mensagem"),
                rs.getObject("id_referencia", Integer.class),
                rs.getBoolean("lida"),
                formatarData(rs.getTimestamp("data_criacao")),
                formatarData(rs.getTimestamp("data_leitura"))
            ),
            idUsuario
        );
    }

    // CONTAR NOTIFICACOES NAO LIDAS

    @GetMapping("/nao-lidas")
    public Map<String, Long> contarNaoLidas(
            @AuthenticationPrincipal Jwt jwt
    ) {

        Integer idUsuario = validarUsuario(jwt);

        Long total = jdbc.queryForObject("""
            SELECT COUNT(*)
            FROM public.notificacao
            WHERE id_usuario = ?
              AND lida = FALSE
            """,
            Long.class,
            idUsuario
        );

        return Map.of(
            "total",
            total == null ? 0L : total
        );
    }

    // MARCAR UMA NOTIFICACAO COMO LIDA

    @PatchMapping("/{id}/lida")
    public Map<String, Object> marcarComoLida(
            @PathVariable Integer id,
            @AuthenticationPrincipal Jwt jwt
    ) {

        Integer idUsuario = validarUsuario(jwt);

        int atualizadas = jdbc.update("""
            UPDATE public.notificacao
            SET lida = TRUE,
                data_leitura = COALESCE(
                    data_leitura,
                    CURRENT_TIMESTAMP
                )
            WHERE id_notificacao = ?
              AND id_usuario = ?
            """,
            id,
            idUsuario
        );

        if (atualizadas == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Notificação não encontrada"
            );
        }

        return Map.of(
            "idNotificacao", id,
            "lida", true
        );
    }

    // MARCAR TODAS COMO LIDAS

    @PatchMapping("/lidas")
    public Map<String, Object> marcarTodasComoLidas(
            @AuthenticationPrincipal Jwt jwt
    ) {

        Integer idUsuario = validarUsuario(jwt);

        int atualizadas = jdbc.update("""
            UPDATE public.notificacao
            SET lida = TRUE,
                data_leitura = COALESCE(
                    data_leitura,
                    CURRENT_TIMESTAMP
                )
            WHERE id_usuario = ?
              AND lida = FALSE
            """,
            idUsuario
        );

        return Map.of(
            "mensagem",
            "Notificações marcadas como lidas",
            "atualizadas",
            atualizadas
        );
    }

    // VALIDAR USUARIO AUTENTICADO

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
                "Token inválido"
            );
        }

        Usuario usuario = usuarios.findById(idUsuario)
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

    // FORMATAR DATA PARA O ANDROID

    private String formatarData(Timestamp data) {
        return data == null
            ? null
            : data.toLocalDateTime().toString();
    }
}
