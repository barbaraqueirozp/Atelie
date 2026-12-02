package atelie_api.controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import atelie_api.config.UploadConfig;
import atelie_api.repository.UsuarioRepository;

@RestController
public class GerenciarObraController {

    private static final Set<String> CATEGORIAS =
            Set.of("Pintura", "Escultura", "Fotografia", "Digital");

    private static final Set<String> TIPOS_IMAGEM =
            Set.of("image/jpeg", "image/png", "image/webp");

    private final JdbcTemplate jdbc;
    private final UsuarioRepository usuarios;

    public GerenciarObraController(
            JdbcTemplate jdbc,
            UsuarioRepository usuarios
    ) {
        this.jdbc = jdbc;
        this.usuarios = usuarios;
    }

    // =========================
    // LISTAR MINHAS OBRAS
    // =========================

    @GetMapping("/minhas-obras")
    public List<Map<String, Object>> listarMinhasObras(
            @AuthenticationPrincipal Jwt jwt
    ) {

        Integer idUsuario = validarUsuario(jwt);

        return jdbc.queryForList("""
                SELECT
                    o.id_obra AS "idObra",
                    o.id_vendedor AS "idVendedor",
                    o.titulo,
                    o.descricao,
                    o.tecnica,
                    o.dimensoes,
                    o.preco,
                    o.status,
                    o.data_cadastro AS "dataCadastro",
                    o.visualizacoes,
                    u.nome_completo AS "nomeVendedor",
                    u.cidade,
                    u.estado,
                    (
                        SELECT i.url_imagem
                        FROM public.imagem_obra i
                        WHERE i.id_obra = o.id_obra
                          AND i.eh_capa = TRUE
                        ORDER BY i.id_imagem
                        LIMIT 1
                    ) AS "imagemCapa"
                FROM public.obra_arte o
                JOIN public.usuario u
                    ON u.id_usuario = o.id_vendedor
                WHERE o.id_vendedor = ?
                  AND o.status IS DISTINCT FROM 'excluida'
                ORDER BY o.data_cadastro DESC
                """, idUsuario);
    }

    // =========================
    // EDITAR OBRA
    // =========================

    @PutMapping(
            value = "/obras/{id}",
            consumes = "multipart/form-data"
    )
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> editarObra(
            @PathVariable Integer id,
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String titulo,
            @RequestParam(required = false) String descricao,
            @RequestParam String tecnica,
            @RequestParam BigDecimal preco,
            @RequestParam(required = false) String dimensoes,
            @RequestParam(required = false) MultipartFile foto
    ) throws IOException {

        Integer idUsuario = validarUsuario(jwt);

        validarPropriedadeEStatus(id, idUsuario);

        if (titulo.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe o título"
            );
        }

        if (!CATEGORIAS.contains(tecnica)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Categoria inválida"
            );
        }

        if (preco.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O preço deve ser maior que zero"
            );
        }

        if (foto != null &&
                (foto.isEmpty() ||
                 !TIPOS_IMAGEM.contains(foto.getContentType()))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Envie uma foto JPG, PNG ou WEBP"
            );
        }

        Path novoArquivo = null;

        try {

            int alteradas = jdbc.update("""
                    UPDATE public.obra_arte
                    SET titulo = ?,
                        descricao = ?,
                        tecnica = ?,
                        preco = ?,
                        dimensoes = ?
                    WHERE id_obra = ?
                      AND id_vendedor = ?
                      AND status IN ('disponivel', 'em_analise')
                      AND NOT EXISTS (
                          SELECT 1
                          FROM public.transacao t
                          WHERE t.id_obra = obra_arte.id_obra
                            AND t.status IS DISTINCT FROM 'cancelada'
                      )
                    """,
                    titulo.trim(),
                    vazioParaNull(descricao),
                    tecnica,
                    preco,
                    vazioParaNull(dimensoes),
                    id,
                    idUsuario
            );

            if (alteradas == 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Esta obra não pode mais ser editada"
                );
            }

            // A imagem só é alterada quando uma nova é enviada.

            if (foto != null) {

                String extensao = switch (foto.getContentType()) {
                    case "image/png" -> ".png";
                    case "image/webp" -> ".webp";
                    default -> ".jpg";
                };

                String nomeArquivo =
                        UUID.randomUUID() + extensao;

                Path pasta =
                        UploadConfig.PASTA_UPLOADS.resolve("obras");

                Files.createDirectories(pasta);

                novoArquivo = pasta.resolve(nomeArquivo);

                foto.transferTo(novoArquivo);

                String url = "/uploads/obras/" + nomeArquivo;

                jdbc.update("""
                        UPDATE public.imagem_obra
                        SET eh_capa = FALSE
                        WHERE id_obra = ?
                          AND eh_capa = TRUE
                        """, id);

                jdbc.update("""
                        INSERT INTO public.imagem_obra
                            (id_obra, url_imagem, eh_capa)
                        VALUES (?, ?, TRUE)
                        """, id, url);
            }

            return Map.of(
                    "idObra", id,
                    "mensagem", "Obra atualizada com sucesso"
            );

        } catch (IOException | RuntimeException erro) {

            if (novoArquivo != null) {
                try {
                    Files.deleteIfExists(novoArquivo);
                } catch (IOException falhaLimpeza) {
                    erro.addSuppressed(falhaLimpeza);
                }
            }

            throw erro;
        }
    }

    // =========================
    // EXCLUSÃO LÓGICA
    // =========================

    @DeleteMapping("/obras/{id}")
    @Transactional
    public Map<String, Object> excluirObra(
            @PathVariable Integer id,
            @AuthenticationPrincipal Jwt jwt
    ) {

        Integer idUsuario = validarUsuario(jwt);

        validarPropriedadeEStatus(id, idUsuario);

        int alteradas = jdbc.update("""
                UPDATE public.obra_arte
                SET status = 'excluida'
                WHERE id_obra = ?
                  AND id_vendedor = ?
                  AND status IN ('disponivel', 'em_analise')
                  AND NOT EXISTS (
                      SELECT 1
                      FROM public.transacao t
                      WHERE t.id_obra = obra_arte.id_obra
                        AND t.status IS DISTINCT FROM 'cancelada'
                  )
                """, id, idUsuario);

        if (alteradas == 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta obra não pode mais ser excluída"
            );
        }

        // Remove a obra das listas de favoritos.

        jdbc.update("""
                DELETE FROM public.favorito
                WHERE id_obra = ?
                """, id);

        return Map.of(
                "idObra", id,
                "status", "excluida",
                "mensagem", "Obra excluída com sucesso"
        );
    }

    // =========================
    // VALIDAR USUÁRIO
    // =========================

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

        if (!"vendedor".equals(usuario.getTipoConta())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Apenas artistas podem gerenciar obras"
            );
        }

        return idUsuario;
    }

    // =========================
    // VALIDAR PROPRIEDADE E STATUS
    // =========================

    private void validarPropriedadeEStatus(
            Integer idObra,
            Integer idUsuario
    ) {

        List<Map<String, Object>> obras = jdbc.queryForList("""
                SELECT id_vendedor, status
                FROM public.obra_arte
                WHERE id_obra = ?
                FOR UPDATE
                """, idObra);

        if (obras.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Obra não encontrada"
            );
        }

        Map<String, Object> obra = obras.get(0);

        Integer idVendedor =
                ((Number) obra.get("id_vendedor")).intValue();

        if (!idVendedor.equals(idUsuario)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Você não pode gerenciar obras de outro artista"
            );
        }

        String status = (String) obra.get("status");

        if (!"disponivel".equals(status)
                && !"em_analise".equals(status)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta obra não pode ser modificada"
            );
        }

        Boolean possuiTransacao = jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1
                    FROM public.transacao
                    WHERE id_obra = ?
                      AND status IS DISTINCT FROM 'cancelada'
                )
                """, Boolean.class, idObra);

        if (Boolean.TRUE.equals(possuiTransacao)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta obra possui uma transação vinculada"
            );
        }
    }

    private static String vazioParaNull(String texto) {
        return texto == null || texto.isBlank()
                ? null
                : texto.trim();
    }
}