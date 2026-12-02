
-- Migration 001: Sistema de favoritos
-- Adiciona favoritos sem excluir dados existentes.

BEGIN;

CREATE TABLE IF NOT EXISTS public.favorito (
    id_usuario INTEGER NOT NULL,
    id_obra INTEGER NOT NULL,
    data_criacao TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT favorito_pkey
        PRIMARY KEY (id_usuario, id_obra),

    CONSTRAINT favorito_usuario_fkey
        FOREIGN KEY (id_usuario)
        REFERENCES public.usuario(id_usuario)
        ON DELETE CASCADE,

    CONSTRAINT favorito_obra_fkey
        FOREIGN KEY (id_obra)
        REFERENCES public.obra_arte(id_obra)
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_favorito_obra
    ON public.favorito (id_obra);

COMMIT;
