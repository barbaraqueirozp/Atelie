
BEGIN;

CREATE TABLE IF NOT EXISTS public.notificacao (
    id_notificacao SERIAL PRIMARY KEY,
    id_usuario INTEGER NOT NULL,
    tipo VARCHAR(50) NOT NULL,
    titulo VARCHAR(150) NOT NULL,
    mensagem TEXT NOT NULL,
    id_referencia INTEGER,
    lida BOOLEAN NOT NULL DEFAULT FALSE,
    data_criacao TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_leitura TIMESTAMP,

    CONSTRAINT fk_notificacao_usuario
        FOREIGN KEY (id_usuario)
        REFERENCES public.usuario(id_usuario)
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_notificacao_usuario_data
    ON public.notificacao(id_usuario, data_criacao DESC);

CREATE INDEX IF NOT EXISTS idx_notificacao_nao_lida
    ON public.notificacao(id_usuario)
    WHERE lida = FALSE;

COMMIT;
