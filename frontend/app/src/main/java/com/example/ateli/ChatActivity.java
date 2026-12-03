package com.example.ateli;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;
import java.util.Map;

public class ChatActivity extends AppCompatActivity {

    private int idConversa;
    private int idUsuario;
    private int ultimaMensagemId;
    private int versao;

    private boolean ativa;
    private boolean carregando;
    private boolean enviando;
    private boolean marcandoLeitura;

    private LinearLayout lista;
    private ScrollView scroll;
    private EditText campoMensagem;
    private Button btnEnviar;
    private TextView status;

    private String assinaturaAnterior = "";

    private final int creme = Color.parseColor("#FFF4E4");
    private final int marrom = Color.parseColor("#261B16");
    private final int coral = Color.parseColor("#C65D43");

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private final Runnable atualizar = new Runnable() {

        @Override
        public void run() {

            if (ativa) {
                carregarMensagens();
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

        idUsuario = Sessao.idUsuario(this);

        idConversa = getIntent().getIntExtra(
                "idConversa", -1);

        String nome = getIntent().getStringExtra(
                "nomeOutroUsuario");

        if (idConversa <= 0 || idUsuario <= 0) {
            finish();
            return;
        }

        getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(creme);
        root.setPadding(dp(16), dp(32), dp(16), dp(12));

        LinearLayout cabecalho = new LinearLayout(this);
        cabecalho.setGravity(Gravity.CENTER_VERTICAL);

        TextView voltar = texto("‹", 32);
        voltar.setGravity(Gravity.CENTER);
        voltar.setOnClickListener(v -> finish());

        cabecalho.addView(voltar,
                new LinearLayout.LayoutParams(
                        dp(42), dp(54)));

        LinearLayout identificacao = new LinearLayout(this);
        identificacao.setOrientation(LinearLayout.VERTICAL);

        TextView titulo = texto(
                nome == null ? "Conversa" : nome, 20);

        titulo.setTypeface(null, Typeface.BOLD);

        TextView subtitulo = texto("Conversa privada", 12);

        identificacao.addView(titulo);
        identificacao.addView(subtitulo);

        cabecalho.addView(identificacao,
                new LinearLayout.LayoutParams(
                        0, -2, 1));

        root.addView(cabecalho);

        status = texto("Carregando mensagens...", 13);
        status.setPadding(dp(8), dp(6), dp(8), dp(6));

        root.addView(status);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        lista.setPadding(0, dp(12), 0, dp(12));

        scroll.addView(lista);

        root.addView(scroll,
                new LinearLayout.LayoutParams(
                        -1, 0, 1));

        LinearLayout entrada = new LinearLayout(this);
        entrada.setGravity(Gravity.CENTER_VERTICAL);
        entrada.setPadding(0, dp(8), 0, 0);

        campoMensagem = new EditText(this);
        campoMensagem.setHint("Digite uma mensagem...");
        campoMensagem.setTextColor(marrom);
        campoMensagem.setTextSize(15);
        campoMensagem.setMaxLines(4);
        campoMensagem.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(2000)
        });

        campoMensagem.setPadding(
                dp(16), dp(12), dp(16), dp(12));

        campoMensagem.setBackground(
                fundo(Color.WHITE, 22));

        entrada.addView(campoMensagem,
                new LinearLayout.LayoutParams(
                        0, -2, 1));

        btnEnviar = new Button(this);
        btnEnviar.setText("Enviar");
        btnEnviar.setAllCaps(false);
        btnEnviar.setTextColor(Color.WHITE);
        btnEnviar.setBackground(fundo(coral, 22));

        LinearLayout.LayoutParams botaoParams =
                new LinearLayout.LayoutParams(
                        dp(85), dp(48));

        botaoParams.leftMargin = dp(8);

        entrada.addView(btnEnviar, botaoParams);

        root.addView(entrada);

        btnEnviar.setOnClickListener(v -> enviar());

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

    private void carregarMensagens() {

        if (!ativa || carregando) return;

        carregando = true;

        int consulta = ++versao;

        ChatRepositorio.listarMensagens(
                idConversa,
                new ChatRepositorio.Resultado<List<Mensagem>>() {

                    @Override
                    public void sucesso(List<Mensagem> mensagens) {

                        if (!ativa || consulta != versao
                                || isFinishing()) return;

                        carregando = false;

                        mostrarMensagens(mensagens);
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

    private void mostrarMensagens(List<Mensagem> mensagens) {

        status.setVisibility(View.GONE);

        if (mensagens == null || mensagens.isEmpty()) {

            lista.removeAllViews();
            assinaturaAnterior = "";

            TextView vazio = texto(
                    "Inicie a conversa enviando uma mensagem.", 14);

            vazio.setGravity(Gravity.CENTER);

            lista.addView(vazio);

            return;
        }

        StringBuilder assinatura = new StringBuilder();

        int maiorRecebidaNaoLida = 0;

        for (Mensagem m : mensagens) {

            assinatura.append(m.getIdMensagem())
                    .append(":")
                    .append(m.isLida())
                    .append(";");

            if (m.getIdRemetente() != idUsuario
                    && !m.isLida()) {

                maiorRecebidaNaoLida = Math.max(
                        maiorRecebidaNaoLida,
                        m.getIdMensagem());
            }
        }

        if (!assinatura.toString().equals(assinaturaAnterior)) {

            int novoUltimo = mensagens.get(
                    mensagens.size() - 1).getIdMensagem();

            boolean rolar = novoUltimo != ultimaMensagemId;

            ultimaMensagemId = novoUltimo;
            assinaturaAnterior = assinatura.toString();

            lista.removeAllViews();

            for (Mensagem mensagem : mensagens) {
                adicionarBalao(mensagem);
            }

            if (rolar) {
                scroll.post(() ->
                        scroll.fullScroll(View.FOCUS_DOWN));
            }
        }

        if (maiorRecebidaNaoLida > 0) {
            marcarLidas(maiorRecebidaNaoLida);
        }
    }

    private void adicionarBalao(Mensagem mensagem) {

        boolean minha =
                mensagem.getIdRemetente() == idUsuario;

        LinearLayout linha = new LinearLayout(this);

        linha.setGravity(minha
                ? Gravity.RIGHT
                : Gravity.LEFT);

        LinearLayout balao = new LinearLayout(this);
        balao.setOrientation(LinearLayout.VERTICAL);

        balao.setPadding(
                dp(14), dp(10), dp(14), dp(8));

        balao.setBackground(fundo(
                minha ? Color.parseColor("#E8C5AC")
                        : Color.WHITE, 16));

        TextView conteudo = texto(mensagem.getTexto(), 16);

        conteudo.setMaxWidth(dp(250));
        conteudo.setTextIsSelectable(true);

        balao.addView(conteudo);

        String data = mensagem.getDataEnvio();
        String hora = "";

        if (data != null && data.length() >= 16) {
            hora = data.substring(11, 16);
        }

        if (minha) {
            hora += mensagem.isLida() ? "  ✓✓" : "  ✓";
        }

        TextView horario = texto(hora, 11);
        horario.setGravity(Gravity.RIGHT);

        balao.addView(horario);

        linha.addView(balao,
                new LinearLayout.LayoutParams(-2, -2));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.bottomMargin = dp(10);

        lista.addView(linha, params);
    }

    private void enviar() {

        if (!ativa || enviando) return;

        String mensagem = campoMensagem.getText()
                .toString().trim();

        if (mensagem.isEmpty()) return;

        enviando = true;
        btnEnviar.setEnabled(false);
        campoMensagem.setEnabled(false);

        ChatRepositorio.enviarMensagem(
                idConversa,
                mensagem,
                new ChatRepositorio.Resultado<Mensagem>() {

                    @Override
                    public void sucesso(Mensagem dado) {

                        if (isFinishing() || isDestroyed()) return;

                        enviando = false;
                        btnEnviar.setEnabled(true);
                        campoMensagem.setEnabled(true);
                        campoMensagem.setText("");

                        carregarMensagens();
                    }

                    @Override
                    public void erro(String mensagemErro) {

                        if (isFinishing() || isDestroyed()) return;

                        enviando = false;
                        btnEnviar.setEnabled(true);
                        campoMensagem.setEnabled(true);

                        Toast.makeText(
                                ChatActivity.this,
                                mensagemErro +
                                " Confira a conversa antes de reenviar.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void marcarLidas(int ateId) {

    if (!ativa || marcandoLeitura) return;

    marcandoLeitura = true;

    ChatRepositorio.marcarComoLidas(
            idConversa,
            ateId,
            new ChatRepositorio.Resultado<Map<String, Integer>>() {

                @Override
                public void sucesso(Map<String, Integer> dado) {

                    marcandoLeitura = false;

                }

                @Override
                public void erro(String mensagem) {

                    marcandoLeitura = false;


                    if (!ativa || isFinishing()
                            || isDestroyed()) return;

                    status.setVisibility(View.VISIBLE);
                    status.setText(
                            "Erro de leitura: " + mensagem
                    );
                }
            });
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