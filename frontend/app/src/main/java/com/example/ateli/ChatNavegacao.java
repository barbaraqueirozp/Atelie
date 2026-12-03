package com.example.ateli;

import android.app.Activity;
import android.content.Intent;
import android.widget.Toast;

public class ChatNavegacao {

    public static void abrir(
            Activity activity,
            int idDestinatario,
            String nomeDestinatario) {

        if (!Sessao.possuiToken(activity)) {
            Toast.makeText(
                    activity,
                    "Faça login para conversar.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (idDestinatario <= 0) {
            Toast.makeText(
                    activity,
                    "Usuário indisponível.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (idDestinatario == Sessao.idUsuario(activity)) {
            Toast.makeText(
                    activity,
                    "Você não pode conversar consigo mesmo.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        ChatRepositorio.iniciarConversa(
                idDestinatario,
                new ChatRepositorio.Resultado<Conversa>() {

                    @Override
                    public void sucesso(Conversa conversa) {

                        if (activity.isFinishing()
                                || activity.isDestroyed()) {
                            return;
                        }

                        if (conversa.getIdConversa() <= 0) {
                            Toast.makeText(
                                    activity,
                                    "Conversa inválida.",
                                    Toast.LENGTH_SHORT
                            ).show();
                            return;
                        }

                        Intent intent = new Intent(
                                activity,
                                ChatActivity.class);

                        intent.putExtra(
                                "idConversa",
                                conversa.getIdConversa());

                        intent.putExtra(
                                "nomeOutroUsuario",
                                nomeDestinatario);

                        activity.startActivity(intent);
                    }

                    @Override
                    public void erro(String mensagem) {

                        if (activity.isFinishing()
                                || activity.isDestroyed()) {
                            return;
                        }

                        Toast.makeText(
                                activity,
                                mensagem,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }
}