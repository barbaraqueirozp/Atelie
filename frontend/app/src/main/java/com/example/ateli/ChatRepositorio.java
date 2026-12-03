package com.example.ateli;

import com.example.ateli.api.ApiClient;


import java.util.Collections;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ChatRepositorio {

    public interface Resultado<T> {

        void sucesso(T dado);

        void erro(String mensagem);
    }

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


                    String mensagemErro =
                            ApiClient.mensagemDeErro(
                                    response,
                                    "Não foi possível realizar a operação."
                            );


                    resultado.erro(mensagemErro);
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

    public static void iniciarConversa(
            int idDestinatario,
            Resultado<Conversa> resultado) {

        executar(
                ApiClient.get().iniciarConversa(
                        Collections.singletonMap(
                                "idDestinatario",
                                idDestinatario
                        )
                ),
                resultado
        );
    }

    public static void listarConversas(
            Resultado<List<Conversa>> resultado) {

        executar(
                ApiClient.get().listarConversas(),
                resultado
        );
    }

    public static void listarMensagens(
            int idConversa,
            Resultado<List<Mensagem>> resultado) {

        executar(
                ApiClient.get().listarMensagens(idConversa),
                resultado
        );
    }

    public static void enviarMensagem(
            int idConversa,
            String texto,
            Resultado<Mensagem> resultado) {

        executar(
                ApiClient.get().enviarMensagem(
                        idConversa,
                        Collections.singletonMap(
                                "texto",
                                texto
                        )
                ),
                resultado
        );
    }

    public static void marcarComoLidas(
            int idConversa,
            int ateIdMensagem,
            Resultado<Map<String, Integer>> resultado) {

        executar(
                ApiClient.get().marcarMensagensLidas(
                        idConversa,
                        Collections.singletonMap(
                                "ateIdMensagem",
                                ateIdMensagem
                        )
                ),
                resultado
        );
    }

    public static void contarNaoLidas(
            Resultado<Map<String, Integer>> resultado) {

        executar(
                ApiClient.get().contarMensagensNaoLidas(),
                resultado
        );
    }
}