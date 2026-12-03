package com.example.ateli.api;

import com.example.ateli.Obra;

import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.PATCH;
import retrofit2.http.DELETE;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Multipart;
import retrofit2.http.Part;
import com.example.ateli.Conversa;
import com.example.ateli.Mensagem;
import retrofit2.http.GET;
import retrofit2.http.PUT;
import retrofit2.http.PATCH;
import retrofit2.http.Path;
import retrofit2.http.Body;
import retrofit2.Call;

public interface AtelieApi {

    // PUBLICAÇÃO DE OBRAS

    @Multipart
    @POST("obras")
    Call<PublicarObraResponse> publicarObra(
            @Part("idVendedor") RequestBody idVendedor,
            @Part("titulo") RequestBody titulo,
            @Part("descricao") RequestBody descricao,
            @Part("tecnica") RequestBody tecnica,
            @Part("preco") RequestBody preco,
            @Part("dimensoes") RequestBody dimensoes,
            @Part MultipartBody.Part foto
    );

    // CADASTRO E LOGIN

    @POST("usuarios")
    Call<UsuarioResponse> cadastrar(
            @Body CadastroRequest dados
    );

    @POST("login")
    Call<UsuarioResponse> login(
            @Body LoginRequest dados
    );

    // CONSULTA PÚBLICA DE OBRAS

    @GET("obras")
    Call<List<Obra>> listarObras(
            @Query("categoria") String categoria
    );

    @GET("obras")
    Call<List<Obra>> listarObrasDoVendedor(
            @Query("vendedor") int idVendedor
    );

    @GET("obras/{id}")
    Call<Obra> buscarObra(
            @Path("id") int id
    );

    // GERENCIAMENTO DE OBRAS

    @GET("minhas-obras")
    Call<List<Obra>> listarMinhasObras();

    @Multipart
    @PUT("obras/{id}")
    Call<Map<String, Object>> editarObra(
            @Path("id") int idObra,
            @Part("titulo") RequestBody titulo,
            @Part("descricao") RequestBody descricao,
            @Part("tecnica") RequestBody tecnica,
            @Part("preco") RequestBody preco,
            @Part("dimensoes") RequestBody dimensoes,
            @Part MultipartBody.Part foto
    );

    @DELETE("obras/{id}")
    Call<Map<String, Object>> excluirObra(
            @Path("id") int idObra
    );

    // PERFIL E ATELIÊ

    @GET("usuarios/{id}/perfil")
    Call<PerfilResponse> buscarPerfil(
            @Path("id") int idUsuario
    );

    @GET("usuarios/{id}/atelie")
    Call<AtelieDados> buscarAtelie(
            @Path("id") int idUsuario
    );

    @PUT("usuarios/{id}/atelie")
    Call<AtelieDados> salvarAtelie(
            @Path("id") int idUsuario,
            @Body AtelieDados dados
    );

    @GET("atelies")
    Call<List<AteliePublicoResponse>> listarAtelies(
            @Query("cidade") String cidade,
            @Query("estado") String estado,
            @Query("especialidade") String especialidade
    );

    // AGENDAMENTO DE VISITAS

    @GET("usuarios/{id}/atelie/agenda")
    Call<AgendaResponse> buscarAgenda(
            @Path("id") int idArtista,
            @Query("inicio") String inicio,
            @Query("dias") int dias
    );

    @POST("usuarios/{id}/atelie/visitas")
    Call<VisitaResponse> agendarVisita(
            @Path("id") int idArtista,
            @Body VisitaRequest pedido
    );

    @GET("usuarios/{id}/atelie/visitas")
    Call<List<VisitaResponse>> listarVisitasRecebidas(
            @Path("id") int idArtista
    );

    @GET("minhas-visitas")
    Call<List<VisitaResponse>> listarMinhasVisitas();

    @PATCH("usuarios/{id}/atelie/visitas/{idVisita}/status")
    Call<VisitaResponse> alterarStatusVisita(
            @Path("id") int idArtista,
            @Path("idVisita") int idVisita,
            @Body Map<String, String> dados
    );

    @PATCH("minhas-visitas/{idVisita}/cancelar")
    Call<VisitaResponse> cancelarVisita(
            @Path("idVisita") int idVisita
    );

    // SISTEMA DE FAVORITOS

    @GET("favoritos")
    Call<List<Obra>> listarFavoritos();

    @PUT("favoritos/{idObra}")
    Call<FavoritoResponse> adicionarFavorito(
            @Path("idObra") int idObra
    );

    @DELETE("favoritos/{idObra}")
    Call<FavoritoResponse> removerFavorito(
            @Path("idObra") int idObra
    );

    // NOTIFICAÇÕES

    @GET("notificacoes")
    Call<List<NotificacaoResponse>> listarNotificacoes();

    @GET("notificacoes/nao-lidas")
    Call<NotificacaoContadorResponse> contarNotificacoesNaoLidas();

    @PATCH("notificacoes/{idNotificacao}/lida")
    Call<Map<String, Object>> marcarNotificacaoComoLida(
            @Path("idNotificacao") int idNotificacao
    );

    @PATCH("notificacoes/lidas")
    Call<Map<String, Object>> marcarTodasNotificacoesComoLidas();

    // SISTEMA DE COMPRAS

    @POST("compras")
    Call<CompraResponse> comprarObra(
            @Body CompraRequest dados
    );

    // HISTÓRICO DE COMPRAS

    @GET("minhas-compras")
    Call<List<HistoricoCompraResponse>> listarMinhasCompras();

    @GET("minhas-compras/{id}")
    Call<HistoricoCompraResponse> detalharMinhaCompra(
            @Path("id") int idTransacao
    );

    // HISTÓRICO DE VENDAS

    @GET("minhas-vendas")
    Call<List<HistoricoVendaResponse>> listarMinhasVendas();

    @GET("minhas-vendas/{id}")
    Call<HistoricoVendaResponse> detalharMinhaVenda(
            @Path("id") int idTransacao
    );
    // CHAT

@POST("chat/conversas")
Call<Conversa> iniciarConversa(
        @Body Map<String, Integer> dados
);

@GET("chat/conversas")
Call<List<Conversa>> listarConversas();

@GET("chat/conversas/{id}/mensagens")
Call<List<Mensagem>> listarMensagens(
        @Path("id") int idConversa
);

@POST("chat/conversas/{id}/mensagens")
Call<Mensagem> enviarMensagem(
        @Path("id") int idConversa,
        @Body Map<String, String> dados
);

@PATCH("chat/conversas/{id}/lidas")
Call<Map<String, Integer>> marcarMensagensLidas(
        @Path("id") int idConversa,
        @Body Map<String, Integer> dados
);

@GET("chat/nao-lidas")
Call<Map<String, Integer>> contarMensagensNaoLidas();

// CONFIGURACOES DA CONTA

@GET("usuarios/{id}/configuracoes")
Call<ConfiguracoesResponse> buscarConfiguracoes(
        @Path("id") int id
);

@PUT("usuarios/{id}/configuracoes")
Call<ConfiguracoesResponse> atualizarConfiguracoes(
        @Path("id") int id,
        @Body AtualizarContaRequest request
);

@PATCH("usuarios/{id}/senha")
Call<Void> alterarSenha(
        @Path("id") int id,
        @Body AlterarSenhaRequest request
);
}
