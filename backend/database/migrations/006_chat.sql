BEGIN;

CREATE TABLE IF NOT EXISTS public.conversa (
    id_conversa INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    id_usuario_1 INTEGER NOT NULL
        REFERENCES public.usuario(id_usuario),

    id_usuario_2 INTEGER NOT NULL
        REFERENCES public.usuario(id_usuario),

    data_criacao TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT ck_conversa_participantes
        CHECK (id_usuario_1 < id_usuario_2),

    CONSTRAINT uq_conversa_participantes
        UNIQUE (id_usuario_1, id_usuario_2)
);

CREATE TABLE IF NOT EXISTS public.mensagem (
    id_mensagem INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    id_conversa INTEGER NOT NULL
        REFERENCES public.conversa(id_conversa)
        ON DELETE CASCADE,

    id_remetente INTEGER NOT NULL
        REFERENCES public.usuario(id_usuario),

    texto VARCHAR(2000) NOT NULL,

    data_envio TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    lida BOOLEAN NOT NULL DEFAULT FALSE,

    data_leitura TIMESTAMP,

    CONSTRAINT ck_mensagem_texto
        CHECK (CHAR_LENGTH(BTRIM(texto)) > 0),

    CONSTRAINT ck_mensagem_leitura
        CHECK (
            (lida = FALSE AND data_leitura IS NULL)
            OR
            (lida = TRUE AND data_leitura IS NOT NULL)
        )
);

CREATE INDEX IF NOT EXISTS idx_conversa_usuario_1
    ON public.conversa(id_usuario_1);

CREATE INDEX IF NOT EXISTS idx_conversa_usuario_2
    ON public.conversa(id_usuario_2);

CREATE INDEX IF NOT EXISTS idx_mensagem_conversa
    ON public.mensagem(id_conversa, id_mensagem DESC);

CREATE INDEX IF NOT EXISTS idx_mensagem_nao_lida
    ON public.mensagem(id_conversa, id_remetente)
    WHERE lida = FALSE;


-- Impede mensagens de usuários que não
-- participam da conversa.

CREATE OR REPLACE FUNCTION public.validar_remetente_mensagem()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM public.conversa c
        WHERE c.id_conversa = NEW.id_conversa
          AND (
              c.id_usuario_1 = NEW.id_remetente
              OR c.id_usuario_2 = NEW.id_remetente
          )
    ) THEN
        RAISE EXCEPTION
            'O remetente nao participa desta conversa'
            USING ERRCODE = '23514';
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_validar_remetente_mensagem
    ON public.mensagem;

CREATE TRIGGER trg_validar_remetente_mensagem
BEFORE INSERT OR UPDATE OF id_conversa, id_remetente
ON public.mensagem
FOR EACH ROW
EXECUTE FUNCTION public.validar_remetente_mensagem();

COMMIT;