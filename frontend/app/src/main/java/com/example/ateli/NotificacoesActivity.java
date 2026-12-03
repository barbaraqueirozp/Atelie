
package com.example.ateli;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.ateli.api.NotificacaoResponse;
import com.example.ateli.databinding.ActivityNotificacoesBinding;

import java.util.List;
import java.util.Map;

public class NotificacoesActivity extends AppCompatActivity {

    private ActivityNotificacoesBinding binding;
    private NotificacaoAdapter adapter;

    private boolean carregando = false;
    private boolean processando = false;

    private long totalNaoLidas = 0;
    private int versaoCarregamento = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityNotificacoesBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        if (!Sessao.possuiToken(this)) {
            finish();
            return;
        }

        configurarEspacamento();
        configurarLista();
        configurarBotoes();
        atualizarContador();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (!isFinishing() && binding != null) {
            carregarNotificacoes();
        }
    }

    private void configurarEspacamento() {

        View raiz = binding.getRoot();

        int esquerda = raiz.getPaddingLeft();
        int direita = raiz.getPaddingRight();
        int topo = raiz.getPaddingTop();
        int inferior = raiz.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(
                raiz,
                (view, windowInsets) -> {

                    Insets barras = windowInsets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    view.setPadding(
                            esquerda + barras.left,
                            topo + barras.top,
                            direita + barras.right,
                            inferior + barras.bottom
                    );

                    return windowInsets;
                }
        );

        ViewCompat.requestApplyInsets(raiz);
    }

    private void configurarLista() {

        adapter = new NotificacaoAdapter(
                this::aoClicarNotificacao
        );

        binding.recyclerNotificacoes.setLayoutManager(
                new LinearLayoutManager(this)
        );

        binding.recyclerNotificacoes.setAdapter(adapter);
    }

    private void configurarBotoes() {

        binding.btnVoltar.setOnClickListener(
                v -> finish()
        );

        binding.btnMarcarTodas.setOnClickListener(
                v -> marcarTodasComoLidas()
        );
    }

    private boolean telaDisponivel() {

        return binding != null
                && !isFinishing()
                && !isDestroyed();
    }

    private void carregarNotificacoes() {

        if (!telaDisponivel() || processando) {
            return;
        }

        int versao = ++versaoCarregamento;

        carregando = true;

        binding.progressoNotificacoes.setVisibility(
                View.VISIBLE
        );

        binding.txtEstadoVazio.setVisibility(View.GONE);

        atualizarContador();

        NotificacaoRepositorio.listar(
                new NotificacaoRepositorio.Resultado<
                        List<NotificacaoResponse>>() {

                    @Override
                    public void sucesso(
                            List<NotificacaoResponse> dados) {

                        if (!telaDisponivel()
                                || versao != versaoCarregamento) {
                            return;
                        }

                        carregando = false;

                        binding.progressoNotificacoes
                                .setVisibility(View.GONE);

                        adapter.atualizarLista(dados);

                        totalNaoLidas = 0;

                        for (NotificacaoResponse notificacao : dados) {

                            if (!notificacao.isLida()) {
                                totalNaoLidas++;
                            }
                        }

                        atualizarContador();

                        if (dados.isEmpty()) {

                            binding.txtEstadoVazio.setText(
                                    "Você ainda não possui notificações."
                            );

                            binding.txtEstadoVazio
                                    .setVisibility(View.VISIBLE);

                        } else {

                            binding.txtEstadoVazio
                                    .setVisibility(View.GONE);
                        }
                    }

                    @Override
                    public void erro(String mensagem) {

                        if (!telaDisponivel()
                                || versao != versaoCarregamento) {
                            return;
                        }

                        carregando = false;

                        binding.progressoNotificacoes
                                .setVisibility(View.GONE);

                        if (adapter.getItemCount() == 0) {

                            binding.txtEstadoVazio.setText(
                                    "Não foi possível carregar as notificações."
                            );

                            binding.txtEstadoVazio
                                    .setVisibility(View.VISIBLE);
                        }

                        atualizarContador();
                        exibirMensagem(mensagem);
                    }
                }
        );
    }

    private void atualizarContador() {

        if (!telaDisponivel()) {
            return;
        }

        String texto;

        if (totalNaoLidas == 1) {

            texto = "1 notificação não lida";

        } else {

            texto = totalNaoLidas
                    + " notificações não lidas";
        }

        binding.txtContadorNotificacoes.setText(texto);

        binding.btnMarcarTodas.setEnabled(
                totalNaoLidas > 0
                        && !carregando
                        && !processando
        );
    }

    private void aoClicarNotificacao(
            NotificacaoResponse notificacao) {

        if (carregando || processando) {
            return;
        }

        if (notificacao.isLida()) {
            return;
        }

        processando = true;
        atualizarContador();

        NotificacaoRepositorio.marcarComoLida(
                notificacao.getIdNotificacao(),
                new NotificacaoRepositorio.Resultado<
                        Map<String, Object>>() {

                    @Override
                    public void sucesso(
                            Map<String, Object> dados) {

                        if (!telaDisponivel()) {
                            return;
                        }

                        processando = false;

                        carregarNotificacoes();
                    }

                    @Override
                    public void erro(String mensagem) {

                        if (!telaDisponivel()) {
                            return;
                        }

                        processando = false;

                        atualizarContador();
                        exibirMensagem(mensagem);
                    }
                }
        );
    }

    private void marcarTodasComoLidas() {

        if (carregando
                || processando
                || totalNaoLidas == 0) {
            return;
        }

        processando = true;
        atualizarContador();

        NotificacaoRepositorio.marcarTodasComoLidas(
                new NotificacaoRepositorio.Resultado<
                        Map<String, Object>>() {

                    @Override
                    public void sucesso(
                            Map<String, Object> dados) {

                        if (!telaDisponivel()) {
                            return;
                        }

                        processando = false;

                        exibirMensagem(
                                "Todas as notificações foram marcadas como lidas."
                        );

                        carregarNotificacoes();
                    }

                    @Override
                    public void erro(String mensagem) {

                        if (!telaDisponivel()) {
                            return;
                        }

                        processando = false;

                        atualizarContador();
                        exibirMensagem(mensagem);
                    }
                }
        );
    }

    private void exibirMensagem(String mensagem) {

        Toast.makeText(
                this,
                mensagem,
                Toast.LENGTH_SHORT
        ).show();
    }

    @Override
    protected void onDestroy() {

        versaoCarregamento++;

        if (binding != null) {
            binding.recyclerNotificacoes.setAdapter(null);
        }

        binding = null;

        super.onDestroy();
    }
}
