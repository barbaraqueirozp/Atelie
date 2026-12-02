
package com.example.ateli;

import androidx.annotation.NonNull;

import com.example.ateli.api.ApiClient;

import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class ObraRepositorio {

    public static final String CATEGORIA_TODAS = "Em alta";
    public static final String PINTURA = "Pintura";
    public static final String ESCULTURA = "Escultura";
    public static final String FOTOGRAFIA = "Fotografia";
    public static final String DIGITAL = "Digital";

    public interface Resultado<T> {
        void sucesso(T dado);
        void erro(String mensagem);
    }

    private ObraRepositorio() { }

    // LISTAGEM PÚBLICA

    public static void listarTodas(
            Resultado<List<Obra>> resultado
    ) {
        listarPorCategoria(CATEGORIA_TODAS, resultado);
    }

    public static void listarPorCategoria(
            String categoria,
            Resultado<List<Obra>> resultado
    ) {

        String filtro = (
                categoria == null
                        || CATEGORIA_TODAS.equals(categoria)
        ) ? null : categoria;

        executar(
                ApiClient.get().listarObras(filtro),
                resultado,
                "Erro ao carregar obras"
        );
    }

    public static void listarDoVendedor(
            int idVendedor,
            Resultado<List<Obra>> resultado
    ) {
        executar(
                ApiClient.get().listarObrasDoVendedor(idVendedor),
                resultado,
                "Erro ao carregar obras"
        );
    }

    public static void buscarPorId(
            int id,
            Resultado<Obra> resultado
    ) {
        executar(
                ApiClient.get().buscarObra(id),
                resultado,
                "Obra não encontrada"
        );
    }

    // LISTAGEM PRIVADA

    public static void listarMinhasObras(
            Resultado<List<Obra>> resultado
    ) {
        executar(
                ApiClient.get().listarMinhasObras(),
                resultado,
                "Erro ao carregar suas obras"
        );
    }

    // EDITAR OBRA

    public static void editarObra(
            int idObra,
            RequestBody titulo,
            RequestBody descricao,
            RequestBody tecnica,
            RequestBody preco,
            RequestBody dimensoes,
            MultipartBody.Part foto,
            Resultado<Map<String, Object>> resultado
    ) {
        executar(
                ApiClient.get().editarObra(
                        idObra,
                        titulo,
                        descricao,
                        tecnica,
                        preco,
                        dimensoes,
                        foto
                ),
                resultado,
                "Erro ao atualizar obra"
        );
    }

    // EXCLUIR OBRA

    public static void excluirObra(
            int idObra,
            Resultado<Map<String, Object>> resultado
    ) {
        executar(
                ApiClient.get().excluirObra(idObra),
                resultado,
                "Erro ao excluir obra"
        );
    }

    // TRATAMENTO PADRONIZADO DAS REQUISIÇÕES

    private static <T> void executar(
            Call<T> chamada,
            Resultado<T> resultado,
            String mensagemPadrao
    ) {

        chamada.enqueue(new Callback<T>() {

            @Override
            public void onResponse(
                    @NonNull Call<T> call,
                    @NonNull Response<T> resp
            ) {

                if (resp.isSuccessful() && resp.body() != null) {

                    resultado.sucesso(resp.body());

                } else {

                    resultado.erro(
                            ApiClient.mensagemDeErro(
                                    resp,
                                    mensagemPadrao
                            )
                    );
                }
            }

            @Override
            public void onFailure(
                    @NonNull Call<T> call,
                    @NonNull Throwable t
            ) {
                resultado.erro("Sem conexão com o servidor");
            }
        });
    }
}
