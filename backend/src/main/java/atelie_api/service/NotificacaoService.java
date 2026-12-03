
package atelie_api.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class NotificacaoService {

    private final JdbcTemplate jdbc;

    public NotificacaoService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void criar(
            Integer idUsuario,
            String tipo,
            String titulo,
            String mensagem,
            Integer idReferencia
    ) {

        jdbc.update("""
            INSERT INTO public.notificacao (
                id_usuario,
                tipo,
                titulo,
                mensagem,
                id_referencia
            )
            VALUES (?, ?, ?, ?, ?)
            """,
            idUsuario,
            tipo,
            titulo,
            mensagem,
            idReferencia
        );
    }
}
