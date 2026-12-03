package com.example.ateli;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.ateli.api.HistoricoVendaResponse;
import com.example.ateli.databinding.ActivityMinhasVendasBinding;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import android.content.Intent;

public class MinhasVendasActivity extends AppCompatActivity {

    private ActivityMinhasVendasBinding binding;

    private VendaAdapter adapter;

    private int versaoConsulta = 0;

    private final NumberFormat formatoMoeda =
            NumberFormat.getCurrencyInstance(
                    new Locale("pt", "BR")
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Verificar autenticação

        if (!Sessao.possuiToken(this)) {

            Toast.makeText(
                    this,
                    "Faça login para acessar suas vendas.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        EdgeToEdge.enable(this);

        binding = ActivityMinhasVendasBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        configurarInsets();
        configurarLista();
        configurarBotoes();
    }

    // =========================
    // CONFIGURAÇÃO DA TELA
    // =========================

    private void configurarInsets() {

        int paddingEsquerdo =
                binding.rootMinhasVendas.getPaddingLeft();

        int paddingDireito =
                binding.rootMinhasVendas.getPaddingRight();

        ViewCompat.setOnApplyWindowInsetsListener(
                binding.rootMinhasVendas,
                (v, insets) -> {

                    Insets barras = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            paddingEsquerdo + barras.left,
                            barras.top,
                            paddingDireito + barras.right,
                            barras.bottom
                    );

                    return insets;
                }
        );
    }

    private void configurarLista() {

        adapter = new VendaAdapter(this::abrirDetalhes);

        binding.rvVendas.setLayoutManager(
                new LinearLayoutManager(this)
        );

        binding.rvVendas.setAdapter(adapter);
    }

    private void configurarBotoes() {

        binding.btnVoltar.setOnClickListener(
                v -> finish()
        );

        binding.btnTentarNovamente.setOnClickListener(
                v -> carregarVendas()
        );
    }

    // =========================
    // ATUALIZAÇÃO AUTOMÁTICA
    // =========================

    @Override
    protected void onResume() {

        super.onResume();

        if (binding != null && !isFinishing()) {

            carregarVendas();
        }
    }

    // =========================
    // CONSULTAR API
    // =========================

    private void carregarVendas() {

        if (!Sessao.possuiToken(this)) {

            Toast.makeText(
                    this,
                    "Sua sessão expirou. Faça login novamente.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        final int consultaAtual = ++versaoConsulta;

        exibirCarregamento();

        VendaRepositorio.listarMinhasVendas(
                new VendaRepositorio.Resultado<
                        List<HistoricoVendaResponse>>() {

                    @Override
                    public void sucesso(
                            List<HistoricoVendaResponse> vendas
                    ) {

                        if (consultaInvalida(consultaAtual)) {
                            return;
                        }

                        exibirVendas(vendas);
                    }

                    @Override
                    public void erro(String mensagem) {

                        if (consultaInvalida(consultaAtual)) {
                            return;
                        }

                        exibirErro(mensagem);
                    }
                }
        );
    }

    private boolean consultaInvalida(int consultaAtual) {

        return isFinishing()
                || isDestroyed()
                || binding == null
                || consultaAtual != versaoConsulta;
    }

    // =========================
    // CARREGAMENTO
    // =========================

    private void exibirCarregamento() {

        adapter.atualizarLista(Collections.emptyList());

        binding.progresso.setVisibility(View.VISIBLE);

        binding.grupoResumoVendas.setVisibility(View.GONE);
        binding.txtTituloHistorico.setVisibility(View.GONE);
        binding.rvVendas.setVisibility(View.GONE);
        binding.grupoEstadoVazio.setVisibility(View.GONE);
        binding.btnTentarNovamente.setVisibility(View.GONE);
    }

    // =========================
    // EXIBIR VENDAS
    // =========================

    private void exibirVendas(
            List<HistoricoVendaResponse> vendas
    ) {

        binding.progresso.setVisibility(View.GONE);

        if (vendas == null || vendas.isEmpty()) {

            exibirEstadoVazio();
            return;
        }

        atualizarResumo(vendas);

        adapter.atualizarLista(vendas);

        binding.grupoResumoVendas.setVisibility(View.VISIBLE);

        binding.txtTituloHistorico.setVisibility(View.VISIBLE);

        binding.rvVendas.setVisibility(View.VISIBLE);

        binding.grupoEstadoVazio.setVisibility(View.GONE);

        binding.btnTentarNovamente.setVisibility(View.GONE);
    }

    // =========================
    // CALCULAR RESUMO
    // =========================

    private void atualizarResumo(
            List<HistoricoVendaResponse> vendas
    ) {

        int quantidadeVendas = 0;

        BigDecimal valorTotal = BigDecimal.ZERO;

        if (vendas != null) {

            for (HistoricoVendaResponse venda : vendas) {

                if (venda == null) {
                    continue;
                }

                boolean finalizada =
                        "finalizada".equalsIgnoreCase(
                                venda.getStatus()
                        );

                if (!finalizada
                        || !venda.isPagamentoSimulado()) {
                    continue;
                }

                quantidadeVendas++;

                if (venda.getValor() != null) {

                    valorTotal = valorTotal.add(
                            venda.getValor()
                    );
                }
            }
        }

        binding.txtTotalVendas.setText(
                String.valueOf(quantidadeVendas)
        );

        binding.txtValorTotalVendas.setText(
                formatoMoeda.format(valorTotal)
        );
    }

    // =========================
    // HISTÓRICO VAZIO
    // =========================

    private void exibirEstadoVazio() {

        adapter.atualizarLista(Collections.emptyList());

        atualizarResumo(Collections.emptyList());

        binding.progresso.setVisibility(View.GONE);

        binding.grupoResumoVendas.setVisibility(View.VISIBLE);

        binding.txtTituloHistorico.setVisibility(View.GONE);

        binding.rvVendas.setVisibility(View.GONE);

        binding.grupoEstadoVazio.setVisibility(View.VISIBLE);

        binding.txtTituloEstadoVazio.setText(
                "Nenhuma venda por enquanto"
        );

        binding.txtEstadoVazio.setText(
                "As obras que você vender aparecerão aqui."
        );

        binding.btnTentarNovamente.setVisibility(View.GONE);
    }

    // =========================
    // ERRO DE CONEXÃO
    // =========================

    private void exibirErro(String mensagem) {

        adapter.atualizarLista(Collections.emptyList());

        binding.progresso.setVisibility(View.GONE);

        binding.grupoResumoVendas.setVisibility(View.GONE);

        binding.txtTituloHistorico.setVisibility(View.GONE);

        binding.rvVendas.setVisibility(View.GONE);

        binding.grupoEstadoVazio.setVisibility(View.VISIBLE);

        binding.txtTituloEstadoVazio.setText(
                "Não foi possível carregar"
        );

        if (mensagem == null || mensagem.trim().isEmpty()) {

            mensagem = "Não foi possível carregar suas vendas.";
        }

        binding.txtEstadoVazio.setText(mensagem);

        binding.btnTentarNovamente.setVisibility(View.VISIBLE);
    }

    // =========================
    // ABRIR DETALHES DA VENDA
    // =========================

    private void abrirDetalhes(
            HistoricoVendaResponse venda
    ) {

        if (venda == null || venda.getIdTransacao() <= 0) {
            return;
        }

        Intent intent = new Intent(
                this,
                DetalheVendaActivity.class
        );

        intent.putExtra(
                DetalheVendaActivity.EXTRA_ID_TRANSACAO,
                venda.getIdTransacao()
        );

        startActivity(intent);
    }

    // =========================
    // ENCERRAMENTO DA ACTIVITY
    // =========================

    @Override
    protected void onDestroy() {

        versaoConsulta++;

        if (binding != null) {

            binding.rvVendas.setAdapter(null);
        }

        adapter = null;
        binding = null;

        super.onDestroy();
    }
}