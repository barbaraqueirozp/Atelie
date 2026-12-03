
package com.example.ateli;

import com.example.ateli.api.ApiClient;
import com.example.ateli.api.AtelieApi;
import com.example.ateli.api.NotificacaoResponse;
import com.example.ateli.api.NotificacaoContadorResponse;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NotificacaoRepositorio {

    public interface Resultado<T> {
        void sucesso(T dados);
        void erro(String mensagem);
    }

    private static AtelieApi api() {
        return ApiClient.get();
    }

    // Listar notificações
    public static void listar(
            Resultado<List<NotificacaoResponse>> resultado) {

        executar(api().listarNotificacoes(), resultado);
    }

    // Contar notificações não lidas
    public static void contarNaoLidas(
            Resultado<NotificacaoContadorResponse> resultado) {

        executar(api().contarNotificacoesNaoLidas(), resultado);
    }

    // Marcar uma notificação como lida
    public static void marcarComoLida(
            int idNotificacao,
            Resultado<Map<String, Object>> resultado) {

        executar(
                api().marcarNotificacaoComoLida(idNotificacao),
                resultado
        );
    }

    // Marcar todas como lidas
    public static void marcarTodasComoLidas(
            Resultado<Map<String, Object>> resultado) {

        executar(
                api().marcarTodasNotificacoesComoLidas(),
                resultado
        );
    }

    // Método genérico para executar as requisições
    private static <T> void executar(
            Call<T> chamada,
            Resultado<T> resultado) {

        chamada.enqueue(new Callback<T>() {

            @Override
            public void onResponse(
                    Call<T> call,
                    Response<T> response) {

                if (response.isSuccessful()
                        && response.body() != null) {

                    resultado.sucesso(response.body());

                } else {

                    switch (response.code()) {

                        case 401:
                            resultado.erro("Sessão expirada.");
                            break;

                        case 403:
                            resultado.erro("Acesso não autorizado.");
                            break;

                        case 404:
                            resultado.erro("Notificação não encontrada.");
                            break;

                        default:
                            resultado.erro(
                                    "Erro na requisição: "
                                            + response.code()
                            );
                            break;
                    }
                }
            }

            @Override
            public void onFailure(
                    Call<T> call,
                    Throwable t) {

                resultado.erro(
                        "Não foi possível conectar ao servidor."
                );
            }
        });
    }
}
