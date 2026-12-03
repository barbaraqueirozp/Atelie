package com.example.ateli;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.ateli.api.UsuarioResponse;

public final class Sessao {

    public static final String COMPRADOR = "comprador";
    public static final String VENDEDOR = "vendedor";

    private static final String CHAVE_TOKEN =
            "token_jwt_criptografado";

    private Sessao() { }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(
                CadastroActivity.PREFS_USUARIO,
                Context.MODE_PRIVATE
        );
    }

    public static void salvar(Context c, UsuarioResponse u) {

        String tokenCriptografado;

        try {
            tokenCriptografado =
                    TokenSeguro.criptografar(u.token);

        } catch (Exception e) {

            sair(c);

            throw new IllegalStateException(
                    "Não foi possível proteger o token da sessão", e
            );
        }

        prefs(c).edit()
                .clear()
                .putInt("id_usuario", u.idUsuario)
                .putString("nome", u.nomeCompleto)
                .putString("email", u.email)
                .putString("tipo_conta",
                        u.tipoConta == null ? COMPRADOR : u.tipoConta)
                .putBoolean("tem_atelie", u.temAtelie)
                .putString(CHAVE_TOKEN, tokenCriptografado)
                .apply();
    }

    // CONFIGURACOES DA CONTA

    public static void atualizarDados(
            Context c,
            String nome,
            String email) {

        if (!possuiToken(c) || idUsuario(c) <= 0) {
            return;
        }

        SharedPreferences.Editor editor = prefs(c).edit();

        if (nome != null) {
            editor.putString("nome", nome);
        }

        if (email != null) {
            editor.putString("email", email);
        }

        editor.apply();
    }

    public static void virouVendedor(Context c) {
        prefs(c).edit()
                .putString("tipo_conta", VENDEDOR)
                .putBoolean("tem_atelie", true)
                .apply();
    }

    public static int idUsuario(Context c) {
        return prefs(c).getInt("id_usuario", -1);
    }

    public static String nome(Context c) {
        return prefs(c).getString("nome", "");
    }

    public static boolean ehVendedor(Context c) {
        return VENDEDOR.equals(
                prefs(c).getString("tipo_conta", COMPRADOR)
        );
    }

    public static boolean temAtelie(Context c) {
        return prefs(c).getBoolean("tem_atelie", false);
    }

    public static String token(Context c) {

        String valor = prefs(c).getString(CHAVE_TOKEN, "");

        if (valor == null || valor.isEmpty()) {
            return "";
        }

        try {

            return TokenSeguro.descriptografar(valor);

        } catch (Exception e) {

            sair(c);

            return "";
        }
    }

    public static boolean possuiToken(Context c) {
        String token = token(c);
        return token != null && !token.isBlank();
    }

    public static void sair(Context c) {
        prefs(c).edit().clear().apply();
    }
}