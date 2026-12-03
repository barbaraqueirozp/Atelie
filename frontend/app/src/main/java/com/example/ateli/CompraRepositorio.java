package com.example.ateli;

import com.example.ateli.api.ApiClient;
import com.example.ateli.api.CompraRequest;
import com.example.ateli.api.CompraResponse;
import com.example.ateli.api.HistoricoCompraResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CompraRepositorio {

    public interface Resultado<T> {

        void sucesso(T dado);

        void erro(String mensagem);
    }

    // REALIZAR COMPRA

    public static void comprar(
            CompraRequest dados,
            Resultado<CompraResponse> resultado
    ) {

        ApiClient.get()
                .comprarObra(dados)
                .enqueue(new Callback<CompraResponse>() {

                    @Override
                    public void onResponse(
                            Call<CompraResponse> call,
                            Response<CompraResponse> response
                    ) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            resultado.sucesso(response.body());

                        } else {

                            resultado.erro(
                                    ApiClient.mensagemDeErro(
                                            response,
                                            "Não foi possível confirmar a compra."
                                    )
                            );
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<CompraResponse> call,
                            Throwable t
                    ) {

                        resultado.erro(
                                "Não foi possível confirmar o resultado "
                                        + "da compra. Verifique sua conexão "
                                        + "antes de tentar novamente."
                        );
                    }
                });
    }

    // LISTAR HISTÓRICO DE COMPRAS

    public static void listarMinhasCompras(
            Resultado<List<HistoricoCompraResponse>> resultado
    ) {

        ApiClient.get()
                .listarMinhasCompras()
                .enqueue(new Callback<List<HistoricoCompraResponse>>() {

                    @Override
                    public void onResponse(
                            Call<List<HistoricoCompraResponse>> call,
                            Response<List<HistoricoCompraResponse>> response
                    ) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            resultado.sucesso(response.body());

                        } else {

                            resultado.erro(
                                    ApiClient.mensagemDeErro(
                                            response,
                                            "Não foi possível carregar suas compras."
                                    )
                            );
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<HistoricoCompraResponse>> call,
                            Throwable t
                    ) {

                        resultado.erro(
                                "Não foi possível carregar suas compras. "
                                        + "Verifique sua conexão."
                        );
                    }
                });
    }

    // CONSULTAR DETALHES DE UMA COMPRA

    public static void detalharMinhaCompra(
            int idTransacao,
            Resultado<HistoricoCompraResponse> resultado
    ) {

        ApiClient.get()
                .detalharMinhaCompra(idTransacao)
                .enqueue(new Callback<HistoricoCompraResponse>() {

                    @Override
                    public void onResponse(
                            Call<HistoricoCompraResponse> call,
                            Response<HistoricoCompraResponse> response
                    ) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            resultado.sucesso(response.body());

                        } else {

                            resultado.erro(
                                    ApiClient.mensagemDeErro(
                                            response,
                                            "Não foi possível carregar os detalhes da compra."
                                    )
                            );
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<HistoricoCompraResponse> call,
                            Throwable t
                    ) {

                        resultado.erro(
                                "Não foi possível carregar os detalhes "
                                        + "da compra. Verifique sua conexão."
                        );
                    }
                });
    }
}