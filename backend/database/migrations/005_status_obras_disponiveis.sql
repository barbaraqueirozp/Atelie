BEGIN;

CREATE OR REPLACE VIEW public.vw_obras_disponiveis AS
SELECT
    o.id_obra,
    o.titulo,
    o.descricao,
    o.tecnica,
    o.dimensoes,
    o.preco,
    o.data_cadastro,
    o.visualizacoes,
    u.id_usuario AS id_vendedor,
    u.nome_completo AS nome_vendedor,
    u.cidade,
    u.estado,
    (
        SELECT i.url_imagem
        FROM public.imagem_obra i
        WHERE i.id_obra = o.id_obra
          AND i.eh_capa = true
        LIMIT 1
    ) AS imagem_capa,
    o.status
FROM public.obra_arte o
JOIN public.usuario u
    ON o.id_vendedor = u.id_usuario
WHERE o.status::text = 'disponivel'::text
ORDER BY o.data_cadastro DESC;

COMMIT;
