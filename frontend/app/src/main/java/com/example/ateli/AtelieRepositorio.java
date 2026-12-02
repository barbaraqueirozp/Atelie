package com.example.ateli;

import androidx.annotation.NonNull;

import com.example.ateli.api.ApiClient;
import com.example.ateli.api.AteliePublicoResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class AtelieRepositorio {

    public interface Resultado<T> {
        void sucesso(T dado);
        void erro(String mensagem);
    }

    private AtelieRepositorio() {
    }

    /** Lista todos os ateliês cadastrados. */
    public static void listarTodos(
            Resultado<List<AteliePublicoResponse>> resultado
    ) {
        listar(null, null, null, resultado);
    }

    /** Lista os ateliês de uma cidade e estado. */
    public static void listarPorLocalizacao(
            String cidade,
            String estado,
            Resultado<List<AteliePublicoResponse>> resultado
    ) {
        listar(cidade, estado, null, resultado);
    }

    /** Lista os ateliês de acordo com os filtros informados. */
    public static void listar(
            String cidade,
            String estado,
            String especialidade,
            Resultado<List<AteliePublicoResponse>> resultado
    ) {

        ApiClient.get()
                .listarAtelies(cidade, estado, especialidade)
                .enqueue(new Callback<List<AteliePublicoResponse>>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<List<AteliePublicoResponse>> call,
                            @NonNull Response<List<AteliePublicoResponse>> resp
                    ) {

                        if (resp.isSuccessful() && resp.body() != null) {

                            resultado.sucesso(resp.body());

                        } else {

                            resultado.erro(
                                    ApiClient.mensagemDeErro(
                                            resp,
                                            "Erro ao carregar ateliês"
                                    )
                            );
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<List<AteliePublicoResponse>> call,
                            @NonNull Throwable t
                    ) {

                        resultado.erro(
                                "Sem conexão com o servidor"
                        );
                    }
                });
    }
}