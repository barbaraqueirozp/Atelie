package com.example.ateli;

import com.example.ateli.api.VisitaResponse;
import com.example.ateli.api.ApiClient;

import java.util.List;
import java.util.Collections;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class VisitaRepositorio {

    private VisitaRepositorio() {
    }

    public interface Resultado<T> {
        void sucesso(T dados);
        void erro(String mensagem);
    }

    public static void listarRecebidas(
            int idArtista,
            Resultado<List<VisitaResponse>> resultado
    ) {
        executar(
                ApiClient.get().listarVisitasRecebidas(idArtista),
                resultado
        );
    }

    public static void listarMinhas(
            Resultado<List<VisitaResponse>> resultado
    ) {
        executar(
                ApiClient.get().listarMinhasVisitas(),
                resultado
        );
    }

    public static void alterarStatus(
            int idArtista,
            int idVisita,
            String status,
            Resultado<VisitaResponse> resultado
    ) {
        executar(
                ApiClient.get().alterarStatusVisita(
                        idArtista,
                        idVisita,
                        Collections.singletonMap("status", status)
                ),
                resultado
        );
    }

    public static void cancelar(
            int idVisita,
            Resultado<VisitaResponse> resultado
    ) {
        executar(
                ApiClient.get().cancelarVisita(idVisita),
                resultado
        );
    }

    private static <T> void executar(
            Call<T> chamada,
            Resultado<T> resultado
    ) {
        chamada.enqueue(new Callback<T>() {

            @Override
            public void onResponse(
                    Call<T> call,
                    Response<T> response
            ) {
                if (response.isSuccessful()
                        && response.body() != null) {

                    resultado.sucesso(response.body());

                } else {

                    resultado.erro(
                            mensagemErro(response.code())
                    );
                }
            }

            @Override
            public void onFailure(
                    Call<T> call,
                    Throwable t
            ) {
                resultado.erro(
                        "Não foi possível conectar ao servidor."
                );
            }
        });
    }

    private static String mensagemErro(int codigo) {

        switch (codigo) {

            case 401:
                return "Sua sessão expirou.";

            case 403:
                return "Você não tem permissão.";

            case 404:
                return "Registro não encontrado.";

            case 409:
                return "Esta visita não pode ser alterada.";

            default:
                return "Erro ao processar solicitação.";
        }
    }
}