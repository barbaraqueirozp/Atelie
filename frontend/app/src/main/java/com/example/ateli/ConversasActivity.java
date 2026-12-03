package com.example.ateli;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class ConversasActivity extends AppCompatActivity {

    private LinearLayout lista;
    private TextView status;
    private boolean ativa;
    private boolean carregando;
    private int versao;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private final int creme = Color.parseColor("#FFF4E4");
    private final int marrom = Color.parseColor("#261B16");

    private final Runnable atualizar = new Runnable() {
        @Override
        public void run() {
            if (ativa) {
                carregarConversas();
                handler.postDelayed(this, 3000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!Sessao.possuiToken(this)) {
            finish();
            return;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(creme);
        root.setPadding(dp(20), dp(32), dp(20), dp(16));

        TextView voltar = texto("‹  Voltar", 18);
        voltar.setPadding(0, dp(12), 0, dp(12));
        voltar.setOnClickListener(v -> finish());

        root.addView(voltar);

        TextView titulo = texto("Conversas", 28);
        titulo.setTypeface(null, Typeface.BOLD);
        root.addView(titulo);

        TextView subtitulo = texto(
                "Converse com compradores e artistas", 14);

        subtitulo.setPadding(0, dp(6), 0, dp(20));
        root.addView(subtitulo);

        status = texto("Carregando conversas...", 15);
        root.addView(status);

        ScrollView scroll = new ScrollView(this);

        lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);

        scroll.addView(lista);

        root.addView(scroll,
                new LinearLayout.LayoutParams(
                        -1, 0, 1));

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (lista == null) return;

        ativa = true;
        handler.removeCallbacks(atualizar);
        handler.post(atualizar);
    }

    @Override
    protected void onPause() {
        ativa = false;
        versao++;
        carregando = false;
        handler.removeCallbacks(atualizar);
        super.onPause();
    }

    private void carregarConversas() {

        if (!ativa || carregando) return;

        carregando = true;
        int consulta = ++versao;

        ChatRepositorio.listarConversas(
                new ChatRepositorio.Resultado<List<Conversa>>() {

                    @Override
                    public void sucesso(List<Conversa> conversas) {

                        if (!ativa || consulta != versao
                                || isFinishing()) return;

                        carregando = false;
                        mostrarConversas(conversas);
                    }

                    @Override
                    public void erro(String mensagem) {

                        if (!ativa || consulta != versao
                                || isFinishing()) return;

                        carregando = false;
                        status.setVisibility(View.VISIBLE);
                        status.setText(mensagem);
                    }
                });
    }

    private void mostrarConversas(List<Conversa> conversas) {

        lista.removeAllViews();

        if (conversas == null || conversas.isEmpty()) {

            status.setVisibility(View.VISIBLE);
            status.setText(
                    "Nenhuma conversa por enquanto.\n\n" +
                    "Encontre uma obra e converse com o artista.");

            return;
        }

        status.setVisibility(View.GONE);

        for (Conversa conversa : conversas) {

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(16), dp(16), dp(16), dp(16));
            card.setBackground(fundo(Color.WHITE, 16));

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(-1, -2);

            params.bottomMargin = dp(12);

            TextView avatar = texto("●", 24);
            avatar.setGravity(Gravity.CENTER);
            avatar.setBackground(
                    fundo(Color.parseColor("#F2DFCA"), 30));

            card.addView(avatar,
                    new LinearLayout.LayoutParams(
                            dp(48), dp(48)));

            LinearLayout detalhes = new LinearLayout(this);
            detalhes.setOrientation(LinearLayout.VERTICAL);
            detalhes.setPadding(dp(14), 0, dp(8), 0);

            TextView nome = texto(
                    conversa.getNomeOutroUsuario(), 17);

            nome.setTypeface(null, Typeface.BOLD);

            String ultima = conversa.getUltimaMensagem();

            TextView mensagem = texto(
                    ultima == null
                            ? "Inicie uma conversa"
                            : ultima, 14);

            mensagem.setMaxLines(2);

            detalhes.addView(nome);
            detalhes.addView(mensagem);

            card.addView(detalhes,
                    new LinearLayout.LayoutParams(
                            0, -2, 1));

            if (conversa.getNaoLidas() > 0) {

                TextView badge = texto(
                        String.valueOf(conversa.getNaoLidas()),
                        13);

                badge.setTextColor(Color.WHITE);
                badge.setGravity(Gravity.CENTER);
                badge.setBackground(
                        fundo(Color.parseColor("#C65D43"), 20));

                card.addView(badge,
                        new LinearLayout.LayoutParams(
                                dp(30), dp(30)));
            }

            card.setOnClickListener(v -> {

                Intent intent = new Intent(
                        this, ChatActivity.class);

                intent.putExtra(
                        "idConversa",
                        conversa.getIdConversa());

                intent.putExtra(
                        "nomeOutroUsuario",
                        conversa.getNomeOutroUsuario());

                startActivity(intent);
            });

            lista.addView(card, params);
        }
    }

    private TextView texto(String valor, int tamanho) {

        TextView view = new TextView(this);
        view.setText(valor);
        view.setTextSize(tamanho);
        view.setTextColor(marrom);

        return view;
    }

    private GradientDrawable fundo(int cor, int raio) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(cor);
        drawable.setCornerRadius(dp(raio));

        return drawable;
    }

    private int dp(int valor) {
        return Math.round(valor *
                getResources().getDisplayMetrics().density);
    }
}