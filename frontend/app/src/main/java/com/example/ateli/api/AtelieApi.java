package com.example.ateli.api;

import com.example.ateli.Obra;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.http.Multipart;
import retrofit2.http.Part;
import retrofit2.http.PUT;
import retrofit2.http.PATCH;
import java.util.Map;
import java.util.List;
import retrofit2.http.DELETE;

public interface AtelieApi {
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
    @POST("usuarios")
    Call<UsuarioResponse> cadastrar(@Body CadastroRequest dados);

    @POST("login")
    Call<UsuarioResponse> login(@Body LoginRequest dados);

    /** categoria pode ser null para trazer todas. */
    @GET("obras")
    Call<List<Obra>> listarObras(@Query("categoria") String categoria);

    /** Obras à venda de um artista (tela de perfil). */
    @GET("obras")
    Call<List<Obra>> listarObrasDoVendedor(@Query("vendedor") int idVendedor);

    @GET("usuarios/{id}/perfil")
    Call<PerfilResponse> buscarPerfil(@Path("id") int idUsuario);

    @GET("obras/{id}")
    Call<Obra> buscarObra(@Path("id") int id);

    @GET("usuarios/{id}/atelie")
    Call<AtelieDados> buscarAtelie(@Path("id") int idUsuario);

    @PUT("usuarios/{id}/atelie")
    Call<AtelieDados> salvarAtelie(
            @Path("id") int idUsuario,
            @Body AtelieDados dados
    );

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
    /** Busca pública de artistas e ateliês. */
    @GET("atelies")
    Call<List<AteliePublicoResponse>> listarAtelies(
            @Query("cidade") String cidade,
            @Query("estado") String estado,
            @Query("especialidade") String especialidade
    );
    // Listar visitas recebidas pelo artista
    @GET("usuarios/{id}/atelie/visitas")
    Call<List<VisitaResponse>> listarVisitasRecebidas(
            @Path("id") int idArtista
    );

    // Listar visitas realizadas pelo usuário
    @GET("minhas-visitas")
    Call<List<VisitaResponse>> listarMinhasVisitas();

    // Confirmar ou recusar visita
    @PATCH("usuarios/{id}/atelie/visitas/{idVisita}/status")
    Call<VisitaResponse> alterarStatusVisita(
            @Path("id") int idArtista,
            @Path("idVisita") int idVisita,
            @Body Map<String, String> dados
    );

    // Cancelar visita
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
}
