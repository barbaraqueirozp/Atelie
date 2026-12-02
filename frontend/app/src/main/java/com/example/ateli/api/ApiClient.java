
package com.example.ateli.api;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.example.ateli.LoginActivity;
import com.example.ateli.Sessao;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import okhttp3.OkHttpClient;
import okhttp3.Request;

import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class ApiClient {

    public static final String BASE_URL =
            "http://10.0.2.2:8080/";

    private static AtelieApi api;
    private static Context appContext;

    private static final Handler handler =
            new Handler(Looper.getMainLooper());

    private ApiClient() { }

    public static synchronized void inicializar(Context context) {
        appContext = context.getApplicationContext();
    }

    public static synchronized AtelieApi get() {

        if (appContext == null) {
            throw new IllegalStateException(
                    "ApiClient ainda não foi inicializado."
            );
        }

        if (api == null) {

            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(chain -> {

                        Request original = chain.request();

                        String caminho = original.url().encodedPath();

                        // Login e cadastro não precisam de token
                        boolean rotaPublica =
                                original.method().equals("POST")
                                        && (caminho.equals("/login")
                                        || caminho.equals("/usuarios"));

                        String token = Sessao.token(appContext);

                        boolean enviouToken =
                                !rotaPublica
                                        && token != null
                                        && !token.trim().isEmpty();

                        Request requisicao = original;

                        if (enviouToken) {

                            requisicao = original.newBuilder()
                                    .header(
                                            "Authorization",
                                            "Bearer " + token
                                    )
                                    .build();
                        }

                        okhttp3.Response resposta =
                                chain.proceed(requisicao);

                        // Trata uma sessão rejeitada pela API
                        if (resposta.code() == 401 && enviouToken) {
                            encerrarSessao(token);
                        }

                        return resposta;
                    })
                    .build();

            api = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(AtelieApi.class);
        }

        return api;
    }

    private static void encerrarSessao(String tokenRejeitado) {

        handler.post(() -> {

            String tokenAtual = Sessao.token(appContext);

            // Evita encerrar uma nova sessão ou abrir
            // várias telas de login simultaneamente
            if (!tokenRejeitado.equals(tokenAtual)) {
                return;
            }

            Sessao.sair(appContext);

            Toast.makeText(
                    appContext,
                    "Sua sessão expirou ou é inválida. Entre novamente.",
                    Toast.LENGTH_LONG
            ).show();

            Intent intent = new Intent(
                    appContext,
                    LoginActivity.class
            );

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            appContext.startActivity(intent);
        });
    }

    /** Monta a URL completa de uma imagem. */
    public static String urlCompleta(String caminho) {

        if (caminho == null || caminho.isEmpty()) return null;

        if (caminho.startsWith("http")) return caminho;

        return BASE_URL + (caminho.startsWith("/")
                ? caminho.substring(1)
                : caminho);
    }

    /** Lê a mensagem de erro devolvida pela API. */
    public static String mensagemDeErro(
            Response<?> resposta,
            String padrao
    ) {
        try {
            if (resposta.errorBody() != null) {

                JsonObject json = JsonParser
                        .parseString(resposta.errorBody().string())
                        .getAsJsonObject();

                if (json.has("message")
                        && !json.get("message").getAsString().isEmpty()) {

                    return json.get("message").getAsString();
                }
            }

        } catch (Exception ignorada) {
            // Usa a mensagem padrão
        }

        return padrao;
    }
}
