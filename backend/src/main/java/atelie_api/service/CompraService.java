package atelie_api.service;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import atelie_api.dto.CompraRequest;
import atelie_api.dto.CompraResponse;
import atelie_api.dto.HistoricoCompraResponse;
import atelie_api.dto.HistoricoVendaResponse;
import atelie_api.repository.UsuarioRepository;

@Service
public class CompraService {

    private final JdbcTemplate jdbc;
    private final UsuarioRepository usuarios;
    private final PagamentoSimuladoService pagamento;
    private final NotificacaoService notificacoes;

    public CompraService(
            JdbcTemplate jdbc,
            UsuarioRepository usuarios,
            PagamentoSimuladoService pagamento,
            NotificacaoService notificacoes
    ) {
        this.jdbc = jdbc;
        this.usuarios = usuarios;
        this.pagamento = pagamento;
        this.notificacoes = notificacoes;
    }

    // =========================
    // REALIZAR COMPRA SIMULADA
    // =========================

    @Transactional
    public CompraResponse comprar(
            Jwt jwt,
            CompraRequest request
    ) {

        Integer idComprador = validarUsuario(jwt);

        if (request == null
                || request.idObra() == null
                || request.idObra() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe uma obra válida"
            );
        }

        String tipo = request.tipoRecebimento();

        if (!"entrega".equals(tipo)
                && !"retirada".equals(tipo)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tipo de recebimento inválido"
            );
        }

        Integer idObra = request.idObra();

        // Bloqueia a obra durante a compra.

        List<Map<String, Object>> obras =
                jdbc.queryForList("""
                    SELECT
                        id_obra,
                        id_vendedor,
                        titulo,
                        preco,
                        status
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

        String titulo = (String) obra.get("titulo");

        BigDecimal valor = (BigDecimal) obra.get("preco");

        String status = (String) obra.get("status");

        // Impede a compra da própria obra.

        if (idComprador.equals(idVendedor)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Você não pode comprar sua própria obra"
            );
        }

        // Verifica disponibilidade.

        if (!"disponivel".equals(status)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta obra não está disponível"
            );
        }

        // Verifica se o vendedor está ativo.

        var vendedor = usuarios.findById(idVendedor)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Vendedor indisponível"
                        )
                );

        if (!"ativo".equals(vendedor.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Vendedor indisponível"
            );
        }

        // Verifica o preço diretamente no banco.

        if (valor == null || valor.signum() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A obra possui um preço inválido"
            );
        }

        // Confere o preço confirmado pelo comprador.
        BigDecimal valorEsperado = request.valorEsperado();

        if (valorEsperado == null || valorEsperado.signum() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe o valor confirmado da obra"
            );
        }

        if (valor.compareTo(valorEsperado) != 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O preço da obra foi alterado. Confira o novo valor antes de confirmar a compra."
            );
        }

        // Verifica se existe outra transação ativa.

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
                    "Esta obra já possui uma transação"
            );
        }

        // Valida o recebimento.

        String endereco;
        String referencia = null;

        if ("entrega".equals(tipo)) {

            endereco = limparTexto(
                    request.enderecoCompleto()
            );

            referencia = limparTexto(
                    request.pontoReferencia()
            );

            if (endereco == null
                    || endereco.length() < 10
                    || endereco.length() > 500) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Informe um endereço de entrega válido"
                );
            }

            if (referencia != null
                    && referencia.length() > 200) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Ponto de referência muito longo"
                );
            }

        } else {

            endereco = buscarEnderecoAtelie(idVendedor);
        }

        // Registra a transação pendente.

        Integer idTransacao;

        try {

            idTransacao = jdbc.queryForObject("""
                    INSERT INTO public.transacao (
                        id_obra,
                        id_comprador,
                        id_vendedor,
                        valor,
                        status,
                        forma_pagamento,
                        pagamento_simulado,
                        tipo_recebimento
                    )
                    VALUES (
                        ?, ?, ?, ?,
                        'pendente',
                        'simulado',
                        TRUE,
                        ?
                    )
                    RETURNING id_transacao
                    """,
                    Integer.class,
                    idObra,
                    idComprador,
                    idVendedor,
                    valor,
                    tipo
            );

        } catch (DuplicateKeyException e) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta obra já possui uma compra registrada"
            );
        }

        // Aprova o pagamento exclusivamente simulado.

        if (!pagamento.aprovarPagamento(valor)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Pagamento simulado não aprovado"
            );
        }

        jdbc.update("""
                UPDATE public.transacao
                SET status = 'aprovada'
                WHERE id_transacao = ?
                """, idTransacao);

        // Registra o endereço de entrega ou retirada.

        jdbc.update("""
                INSERT INTO public.localizacao_entrega (
                    id_transacao,
                    endereco_completo,
                    ponto_referencia,
                    status
                )
                VALUES (?, ?, ?, 'gerada')
                """,
                idTransacao,
                endereco,
                referencia
        );

        // Finaliza a transação.
        // As triggers atualizam a obra e a data da venda.

        jdbc.update("""
                UPDATE public.transacao
                SET status = 'finalizada',
                    data_finalizacao = CURRENT_TIMESTAMP
                WHERE id_transacao = ?
                """, idTransacao);

        // Remove a obra vendida dos favoritos.

        jdbc.update("""
                DELETE FROM public.favorito
                WHERE id_obra = ?
                """, idObra);

        // Notifica o comprador.

        notificacoes.criar(
                idComprador,
                "COMPRA_CONFIRMADA",
                "Compra simulada confirmada",
                "Sua compra da obra \"" + titulo
                        + "\" foi confirmada. "
                        + "Nenhuma cobrança foi realizada.",
                idTransacao
        );

        // Notifica o artista.

        notificacoes.criar(
                idVendedor,
                "VENDA_REALIZADA",
                "Nova venda simulada",
                "A obra \"" + titulo
                        + "\" foi adquirida em uma "
                        + "compra simulada.",
                idTransacao
        );

        return buscarCompra(idTransacao, idComprador);
    }

    // =========================
    // BUSCAR COMPRA REGISTRADA
    // =========================

    // =========================
    // HISTÓRICO DO COMPRADOR
    // =========================

    private static final String SQL_HISTORICO = """
            SELECT t.id_transacao, t.id_obra, t.id_vendedor,
                   o.titulo AS titulo_obra,
                   u.nome_completo AS nome_artista,
                   (SELECT i.url_imagem FROM public.imagem_obra i
                    WHERE i.id_obra = o.id_obra AND i.eh_capa = TRUE
                    ORDER BY i.url_imagem LIMIT 1) AS imagem_capa,
                   t.valor, t.status, t.forma_pagamento,
                   t.pagamento_simulado, t.tipo_recebimento,
                   l.endereco_completo, l.ponto_referencia,
                   t.data_transacao, t.data_finalizacao
            FROM public.transacao t
            JOIN public.obra_arte o ON o.id_obra = t.id_obra
            JOIN public.usuario u ON u.id_usuario = t.id_vendedor
            LEFT JOIN public.localizacao_entrega l
                ON l.id_transacao = t.id_transacao
            WHERE t.id_comprador = ?
            """;

    @Transactional(readOnly = true)
    public List<HistoricoCompraResponse> listarMinhasCompras(Jwt jwt) {
        Integer idComprador = validarUsuario(jwt);
        return jdbc.query(SQL_HISTORICO
                + " ORDER BY t.data_transacao DESC NULLS LAST, t.id_transacao DESC",
                this::mapearHistorico, idComprador);
    }

    @Transactional(readOnly = true)
    public HistoricoCompraResponse detalharMinhaCompra(Jwt jwt, Integer idTransacao) {
        Integer idComprador = validarUsuario(jwt);
        if (idTransacao == null || idTransacao <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Informe um pedido válido");
        }
        return jdbc.query(SQL_HISTORICO + " AND t.id_transacao = ?",
                this::mapearHistorico, idComprador, idTransacao)
                .stream().findFirst().orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND,
                                "Compra não encontrada"));
    }

    private HistoricoCompraResponse mapearHistorico(
            java.sql.ResultSet rs, int rowNum) throws java.sql.SQLException {
        return new HistoricoCompraResponse(
                rs.getInt("id_transacao"), rs.getInt("id_obra"),
                rs.getInt("id_vendedor"), rs.getString("titulo_obra"),
                rs.getString("nome_artista"), rs.getString("imagem_capa"),
                rs.getBigDecimal("valor"), rs.getString("status"),
                rs.getString("forma_pagamento"), rs.getBoolean("pagamento_simulado"),
                rs.getString("tipo_recebimento"), rs.getString("endereco_completo"),
                rs.getString("ponto_referencia"),
                formatarData(rs.getTimestamp("data_transacao")),
                formatarData(rs.getTimestamp("data_finalizacao")));
    }

    // =========================
    // HISTÓRICO DO VENDEDOR
    // =========================

    private static final String SQL_HISTORICO_VENDAS = """
            SELECT t.id_transacao, t.id_obra, t.id_comprador,
                   o.titulo AS titulo_obra,
                   u.nome_completo AS nome_comprador,
                   (SELECT i.url_imagem FROM public.imagem_obra i
                    WHERE i.id_obra = o.id_obra AND i.eh_capa = TRUE
                    ORDER BY i.url_imagem LIMIT 1) AS imagem_capa,
                   t.valor, t.status, t.forma_pagamento,
                   t.pagamento_simulado, t.tipo_recebimento,
                   l.endereco_completo, l.ponto_referencia,
                   t.data_transacao, t.data_finalizacao
            FROM public.transacao t
            JOIN public.obra_arte o ON o.id_obra = t.id_obra
            JOIN public.usuario u ON u.id_usuario = t.id_comprador
            LEFT JOIN public.localizacao_entrega l
                ON l.id_transacao = t.id_transacao
            WHERE t.id_vendedor = ?
            """;

    @Transactional(readOnly = true)
    public List<HistoricoVendaResponse> listarMinhasVendas(Jwt jwt) {
        Integer idVendedor = validarVendedor(jwt);
        return jdbc.query(SQL_HISTORICO_VENDAS
                + " ORDER BY t.data_transacao DESC NULLS LAST, t.id_transacao DESC",
                this::mapearHistoricoVenda, idVendedor);
    }

    @Transactional(readOnly = true)
    public HistoricoVendaResponse detalharMinhaVenda(Jwt jwt, Integer idTransacao) {
        Integer idVendedor = validarVendedor(jwt);
        if (idTransacao == null || idTransacao <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Informe um pedido válido");
        }
        return jdbc.query(SQL_HISTORICO_VENDAS + " AND t.id_transacao = ?",
                this::mapearHistoricoVenda, idVendedor, idTransacao)
                .stream().findFirst().orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND,
                                "Venda não encontrada"));
    }

    private HistoricoVendaResponse mapearHistoricoVenda(
            java.sql.ResultSet rs, int rowNum) throws java.sql.SQLException {
        return new HistoricoVendaResponse(
                rs.getInt("id_transacao"), rs.getInt("id_obra"),
                rs.getInt("id_comprador"), rs.getString("titulo_obra"),
                rs.getString("nome_comprador"), rs.getString("imagem_capa"),
                rs.getBigDecimal("valor"), rs.getString("status"),
                rs.getString("forma_pagamento"), rs.getBoolean("pagamento_simulado"),
                rs.getString("tipo_recebimento"), rs.getString("endereco_completo"),
                rs.getString("ponto_referencia"),
                formatarData(rs.getTimestamp("data_transacao")),
                formatarData(rs.getTimestamp("data_finalizacao")));
    }

    private Integer validarVendedor(Jwt jwt) {
        Integer idUsuario = validarUsuario(jwt);
        Boolean vendedor = jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM public.usuario
                    WHERE id_usuario = ?
                      AND status = 'ativo'
                      AND tipo_conta = 'vendedor'
                )
                """, Boolean.class, idUsuario);
        if (!Boolean.TRUE.equals(vendedor)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Acesso exclusivo para vendedores ativos");
        }
        return idUsuario;
    }

    private CompraResponse buscarCompra(
            Integer idTransacao,
            Integer idUsuario
    ) {

        return jdbc.queryForObject("""
                SELECT
                    t.id_transacao,
                    t.id_obra,
                    t.id_comprador,
                    t.id_vendedor,
                    o.titulo AS titulo_obra,
                    t.valor,
                    t.status,
                    t.forma_pagamento,
                    t.pagamento_simulado,
                    t.tipo_recebimento,
                    l.endereco_completo,
                    t.data_transacao,
                    t.data_finalizacao
                FROM public.transacao t
                JOIN public.obra_arte o
                    ON o.id_obra = t.id_obra
                LEFT JOIN public.localizacao_entrega l
                    ON l.id_transacao = t.id_transacao
                WHERE t.id_transacao = ?
                  AND t.id_comprador = ?
                """,
                (rs, rowNum) -> new CompraResponse(
                        rs.getInt("id_transacao"),
                        rs.getInt("id_obra"),
                        rs.getInt("id_comprador"),
                        rs.getInt("id_vendedor"),
                        rs.getString("titulo_obra"),
                        rs.getBigDecimal("valor"),
                        rs.getString("status"),
                        rs.getString("forma_pagamento"),
                        rs.getBoolean("pagamento_simulado"),
                        rs.getString("tipo_recebimento"),
                        rs.getString("endereco_completo"),
                        formatarData(
                                rs.getTimestamp("data_transacao")
                        ),
                        formatarData(
                                rs.getTimestamp("data_finalizacao")
                        )
                ),
                idTransacao,
                idUsuario
        );
    }

    // =========================
    // ENDEREÇO DE RETIRADA
    // =========================

    private String buscarEnderecoAtelie(
            Integer idVendedor
    ) {

        List<String> enderecos = jdbc.query("""
                SELECT CONCAT_WS(
                    ', ',
                    logradouro,
                    numero,
                    NULLIF(TRIM(complemento), ''),
                    bairro,
                    cidade || ' - ' || estado,
                    'CEP: ' || cep
                ) AS endereco
                FROM public.atelie
                WHERE id_usuario = ?
                """,
                (rs, rowNum) -> rs.getString("endereco"),
                idVendedor
        );

        if (enderecos.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Este artista não possui ateliê para retirada"
            );
        }

        return enderecos.get(0);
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
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Usuário não encontrado"
                        )
                );

        if (!"ativo".equals(usuario.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Conta indisponível"
            );
        }

        return idUsuario;
    }

    private static String limparTexto(String texto) {

        return texto == null || texto.isBlank()
                ? null
                : texto.trim();
    }

    private static String formatarData(Timestamp data) {

        return data == null
                ? null
                : data.toLocalDateTime().toString();
    }
}
