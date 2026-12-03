package com.example.ateli;

import androidx.annotation.NonNull;

import com.example.ateli.api.ApiClient;
import com.example.ateli.api.HistoricoVendaResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class VendaRepositorio {

    public interface Resultado<T> {

        void sucesso(T dado);

        void erro(String mensagem);
    }

    // =========================
    // LISTAR MINHAS VENDAS
    // =========================

    public static void listarMinhasVendas(
            Resultado<List<HistoricoVendaResponse>> resultado
    ) {

        ApiClient.get()
                .listarMinhasVendas()
                .enqueue(
                        new Callback<List<HistoricoVendaResponse>>() {

                            @Override
                            public void onResponse(
                                    @NonNull Call<List<HistoricoVendaResponse>> call,
                                    @NonNull Response<List<HistoricoVendaResponse>> response
                            ) {

                                if (response.isSuccessful()
                                        && response.body() != null) {

                                    resultado.sucesso(response.body());

                                } else {

                                    resultado.erro(
                                            ApiClient.mensagemDeErro(
                                                    response,
                                                    "Não foi possível carregar suas vendas."
                                            )
                                    );
                                }
                            }

                            @Override
                            public void onFailure(
                                    @NonNull Call<List<HistoricoVendaResponse>> call,
                                    @NonNull Throwable t
                            ) {

                                resultado.erro(
                                        "Não foi possível conectar ao servidor. "
                                                + "Verifique sua conexão."
                                );
                            }
                        });
    }

    // =========================
    // DETALHAR MINHA VENDA
    // =========================

    public static void detalharMinhaVenda(
            int idTransacao,
            Resultado<HistoricoVendaResponse> resultado
    ) {

        ApiClient.get()
                .detalharMinhaVenda(idTransacao)
                .enqueue(
                        new Callback<HistoricoVendaResponse>() {

                            @Override
                            public void onResponse(
                                    @NonNull Call<HistoricoVendaResponse> call,
                                    @NonNull Response<HistoricoVendaResponse> response
                            ) {

                                if (response.isSuccessful()
                                        && response.body() != null) {

                                    resultado.sucesso(response.body());

                                } else {

                                    resultado.erro(
                                            ApiClient.mensagemDeErro(
                                                    response,
                                                    "Não foi possível carregar os detalhes da venda."
                                            )
                                    );
                                }
                            }

                            @Override
                            public void onFailure(
                                    @NonNull Call<HistoricoVendaResponse> call,
                                    @NonNull Throwable t
                            ) {

                                resultado.erro(
                                        "Não foi possível conectar ao servidor. "
                                                + "Verifique sua conexão."
                                );
                            }
                        });
    }
}