
package com.example.ateli;

import androidx.annotation.NonNull;

import com.example.ateli.api.ApiClient;
import com.example.ateli.api.FavoritoResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class FavoritoRepositorio {

    public interface Resultado<T> {
        void sucesso(T dado);
        void erro(String mensagem);
    }

    private FavoritoRepositorio() { }

    public static void listar(
            Resultado<List<Obra>> resultado
    ) {
        executar(
                ApiClient.get().listarFavoritos(),
                resultado,
                "Erro ao carregar favoritos"
        );
    }

    public static void adicionar(
            int idObra,
            Resultado<FavoritoResponse> resultado
    ) {
        executar(
                ApiClient.get().adicionarFavorito(idObra),
                resultado,
                "Erro ao adicionar favorito"
        );
    }

    public static void remover(
            int idObra,
            Resultado<FavoritoResponse> resultado
    ) {
        executar(
                ApiClient.get().removerFavorito(idObra),
                resultado,
                "Erro ao remover favorito"
        );
    }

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
                if (resp.isSuccessful()
                        && resp.body() != null) {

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
                resultado.erro(
                        "Sem conexão com o servidor"
                );
            }
        });
    }
}
