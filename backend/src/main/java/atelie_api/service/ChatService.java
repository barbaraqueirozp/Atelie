package atelie_api.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;

@Service
public class ChatService {

    private final JdbcTemplate jdbc;

    public ChatService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private int usuarioAutenticado(Jwt jwt) {

        if (jwt == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario nao autenticado");
        }

        int id;

        try {
            id = Integer.parseInt(jwt.getSubject());
        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Token invalido");
        }

        validarUsuarioAtivo(id);

        return id;
    }

    private void validarUsuarioAtivo(int id) {

        Boolean ativo = jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1
                    FROM public.usuario
                    WHERE id_usuario = ?
                    AND status = 'ativo'
                )
                """, Boolean.class, id);

        if (!Boolean.TRUE.equals(ativo)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Usuario indisponivel");
        }
    }

    private void validarParticipante(
            int idConversa, int idUsuario) {

        Boolean participa = jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1
                    FROM public.conversa
                    WHERE id_conversa = ?
                    AND (
                        id_usuario_1 = ?
                        OR id_usuario_2 = ?
                    )
                )
                """, Boolean.class,
                idConversa, idUsuario, idUsuario);

        if (!Boolean.TRUE.equals(participa)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Conversa nao encontrada");
        }
    }

    @Transactional
    public Map<String, Object> iniciarConversa(
            Jwt jwt, Integer destinatario) {

        int remetente = usuarioAutenticado(jwt);

        if (destinatario == null || destinatario <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Destinatario invalido");
        }

        if (remetente == destinatario) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Voce nao pode conversar consigo mesmo");
        }

        validarUsuarioAtivo(destinatario);

        int usuario1 = Math.min(remetente, destinatario);
        int usuario2 = Math.max(remetente, destinatario);

        jdbc.update("""
                INSERT INTO public.conversa
                    (id_usuario_1, id_usuario_2)
                VALUES (?, ?)
                ON CONFLICT
                    (id_usuario_1, id_usuario_2)
                DO NOTHING
                """, usuario1, usuario2);

        return jdbc.queryForMap("""
                SELECT
                    id_conversa AS "idConversa"
                FROM public.conversa
                WHERE id_usuario_1 = ?
                AND id_usuario_2 = ?
                """, usuario1, usuario2);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listarConversas(
            Jwt jwt) {

        int usuario = usuarioAutenticado(jwt);

        return jdbc.queryForList("""
                SELECT
                    c.id_conversa AS "idConversa",
                    u.id_usuario AS "idOutroUsuario",
                    u.nome_completo AS "nomeOutroUsuario",
                    u.tipo_conta AS "tipoConta",
                    ultima.texto AS "ultimaMensagem",
                    ultima.data_envio AS "dataUltimaMensagem",
                    (
                        SELECT COUNT(*)
                        FROM public.mensagem m
                        WHERE m.id_conversa = c.id_conversa
                        AND m.id_remetente <> ?
                        AND m.lida = FALSE
                    ) AS "naoLidas"
                FROM public.conversa c
                JOIN public.usuario u
                    ON u.id_usuario = CASE
                        WHEN c.id_usuario_1 = ?
                        THEN c.id_usuario_2
                        ELSE c.id_usuario_1
                    END
                LEFT JOIN LATERAL (
                    SELECT texto, data_envio
                    FROM public.mensagem
                    WHERE id_conversa = c.id_conversa
                    ORDER BY id_mensagem DESC
                    LIMIT 1
                ) ultima ON TRUE
                WHERE c.id_usuario_1 = ?
                    OR c.id_usuario_2 = ?
                ORDER BY
                    COALESCE(
                        ultima.data_envio,
                        c.data_criacao
                    ) DESC,
                    c.id_conversa DESC
                """, usuario, usuario, usuario, usuario);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listarMensagens(
            Jwt jwt, int idConversa) {

        int usuario = usuarioAutenticado(jwt);

        validarParticipante(idConversa, usuario);

        return jdbc.queryForList("""
                SELECT *
                FROM (
                    SELECT
                        m.id_mensagem AS "idMensagem",
                        m.id_conversa AS "idConversa",
                        m.id_remetente AS "idRemetente",
                        u.nome_completo AS "nomeRemetente",
                        m.texto AS "texto",
                        m.data_envio AS "dataEnvio",
                        m.lida AS "lida",
                        m.data_leitura AS "dataLeitura"
                    FROM public.mensagem m
                    JOIN public.usuario u
                        ON u.id_usuario = m.id_remetente
                    WHERE m.id_conversa = ?
                    ORDER BY m.id_mensagem DESC
                    LIMIT 100
                ) recentes
                ORDER BY "idMensagem" ASC
                """, idConversa);
    }

    @Transactional
    public Map<String, Object> enviarMensagem(
            Jwt jwt, int idConversa, String texto) {

        int usuario = usuarioAutenticado(jwt);

        validarParticipante(idConversa, usuario);

        if (texto == null || texto.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Mensagem vazia");
        }

        texto = texto.strip();

        if (texto.codePointCount(0, texto.length()) > 2000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Mensagem muito longa");
        }

        Integer destinatario = jdbc.queryForObject("""
                SELECT CASE
                    WHEN id_usuario_1 = ?
                    THEN id_usuario_2
                    ELSE id_usuario_1
                END
                FROM public.conversa
                WHERE id_conversa = ?
                """, Integer.class, usuario, idConversa);

        validarUsuarioAtivo(destinatario);

        return jdbc.queryForMap("""
                INSERT INTO public.mensagem
                    (id_conversa, id_remetente, texto)
                VALUES (?, ?, ?)
                RETURNING
                    id_mensagem AS "idMensagem",
                    id_conversa AS "idConversa",
                    id_remetente AS "idRemetente",
                    texto AS "texto",
                    data_envio AS "dataEnvio",
                    lida AS "lida"
                """, idConversa, usuario, texto);
    }

    @Transactional
    public Map<String, Object> marcarComoLidas(
            Jwt jwt,
            int idConversa,
            Integer ateIdMensagem) {

        int usuario = usuarioAutenticado(jwt);

        validarParticipante(idConversa, usuario);

        if (ateIdMensagem == null || ateIdMensagem <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Identificador de mensagem invalido");
        }

        int quantidade = jdbc.update("""
                UPDATE public.mensagem
                SET lida = TRUE,
                    data_leitura = CURRENT_TIMESTAMP
                WHERE id_conversa = ?
                AND id_remetente <> ?
                AND id_mensagem <= ?
                AND lida = FALSE
                """, idConversa, usuario, ateIdMensagem);

        return Map.of("mensagensAtualizadas", quantidade);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> contarNaoLidas(Jwt jwt) {

        int usuario = usuarioAutenticado(jwt);

        Long quantidade = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM public.mensagem m
                JOIN public.conversa c
                    ON c.id_conversa = m.id_conversa
                WHERE (
                    c.id_usuario_1 = ?
                    OR c.id_usuario_2 = ?
                )
                AND m.id_remetente <> ?
                AND m.lida = FALSE
                """, Long.class, usuario, usuario, usuario);

        return Map.of("quantidade", quantidade);
    }
}