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

import com.example.ateli.api.HistoricoCompraResponse;
import com.example.ateli.databinding.ActivityMinhasComprasBinding;

import java.util.Collections;
import java.util.List;
import android.content.Intent;

public class MinhasComprasActivity extends AppCompatActivity {

    private ActivityMinhasComprasBinding binding;

    private CompraAdapter adapter;

    private int versaoConsulta = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        if (!Sessao.possuiToken(this)) {

            Toast.makeText(
                    this,
                    "Faça login para acessar suas compras.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        EdgeToEdge.enable(this);

        binding = ActivityMinhasComprasBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        configurarInsets();
        configurarLista();
        configurarBotoes();
    }

    // ESPAÇAMENTO DAS BARRAS DO SISTEMA

    private void configurarInsets() {

        int paddingEsquerdo =
                binding.getRoot().getPaddingLeft();

        int paddingDireito =
                binding.getRoot().getPaddingRight();

        ViewCompat.setOnApplyWindowInsetsListener(
                binding.getRoot(),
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

        ViewCompat.requestApplyInsets(binding.getRoot());
    }

    // CONFIGURAÇÃO DO RECYCLERVIEW

    private void configurarLista() {

        adapter = new CompraAdapter(this::abrirDetalhes);

        binding.rvCompras.setLayoutManager(
                new LinearLayoutManager(this)
        );

        binding.rvCompras.setAdapter(adapter);
    }

    // CONFIGURAÇÃO DOS BOTÕES

    private void configurarBotoes() {

        binding.btnVoltar.setOnClickListener(
                v -> finish()
        );

        binding.btnTentarNovamente.setOnClickListener(
                v -> carregarCompras()
        );
    }

    // ATUALIZAR HISTÓRICO AO ABRIR A TELA

    @Override
    protected void onResume() {

        super.onResume();

        if (binding != null && !isFinishing()) {
            carregarCompras();
        }
    }

    // CONSULTAR COMPRAS NA API

    private void carregarCompras() {

        if (!Sessao.possuiToken(this)) {
            finish();
            return;
        }

        final int consultaAtual = ++versaoConsulta;

        exibirCarregamento();

        CompraRepositorio.listarMinhasCompras(
                new CompraRepositorio.Resultado<List<HistoricoCompraResponse>>() {

                    @Override
                    public void sucesso(
                            List<HistoricoCompraResponse> compras
                    ) {

                        if (consultaInvalida(consultaAtual)) {
                            return;
                        }

                        exibirCompras(compras);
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

    // ESTADO DE CARREGAMENTO

    private void exibirCarregamento() {

        adapter.atualizarLista(Collections.emptyList());

        binding.progresso.setVisibility(View.VISIBLE);

        binding.rvCompras.setVisibility(View.GONE);

        binding.txtTotalCompras.setVisibility(View.GONE);

        binding.grupoEstadoVazio.setVisibility(View.GONE);

        binding.btnTentarNovamente.setVisibility(View.GONE);
    }

    // EXIBIR COMPRAS RECEBIDAS

    private void exibirCompras(
            List<HistoricoCompraResponse> compras
    ) {

        binding.progresso.setVisibility(View.GONE);

        if (compras == null || compras.isEmpty()) {

            exibirEstadoVazio();
            return;
        }

        adapter.atualizarLista(compras);

        int total = compras.size();

        String textoTotal = total == 1
                ? "1 compra registrada"
                : total + " compras registradas";

        binding.txtTotalCompras.setText(textoTotal);

        binding.txtTotalCompras.setVisibility(View.VISIBLE);

        binding.rvCompras.setVisibility(View.VISIBLE);

        binding.grupoEstadoVazio.setVisibility(View.GONE);

        binding.btnTentarNovamente.setVisibility(View.GONE);
    }

    // HISTÓRICO VAZIO

    private void exibirEstadoVazio() {

        adapter.atualizarLista(Collections.emptyList());

        binding.progresso.setVisibility(View.GONE);

        binding.rvCompras.setVisibility(View.GONE);

        binding.txtTotalCompras.setVisibility(View.GONE);

        binding.grupoEstadoVazio.setVisibility(View.VISIBLE);

        binding.txtTituloEstadoVazio.setText(
                "Nenhuma compra por enquanto"
        );

        binding.txtEstadoVazio.setText(
                "As obras que você adquirir aparecerão aqui."
        );

        binding.btnTentarNovamente.setVisibility(View.GONE);
    }

    // ERRO DE CONSULTA

    private void exibirErro(String mensagem) {

        adapter.atualizarLista(Collections.emptyList());

        binding.progresso.setVisibility(View.GONE);

        binding.rvCompras.setVisibility(View.GONE);

        binding.txtTotalCompras.setVisibility(View.GONE);

        binding.grupoEstadoVazio.setVisibility(View.VISIBLE);

        binding.txtTituloEstadoVazio.setText(
                "Não foi possível carregar"
        );

        binding.txtEstadoVazio.setText(
                mensagem == null || mensagem.trim().isEmpty()
                        ? "Verifique sua conexão e tente novamente."
                        : mensagem
        );

        binding.btnTentarNovamente.setVisibility(View.VISIBLE);
    }

    // ABRIR DETALHES DA COMPRA

    private void abrirDetalhes(
            HistoricoCompraResponse compra
    ) {

        if (compra == null || compra.getIdTransacao() <= 0) {
            return;
        }

        Intent intent = new Intent(
                this,
                DetalheCompraActivity.class
        );

        intent.putExtra(
                DetalheCompraActivity.EXTRA_ID_TRANSACAO,
                compra.getIdTransacao()
        );

        startActivity(intent);
    }
    @Override
    protected void onDestroy() {

        versaoConsulta++;

        if (binding != null) {
            binding.rvCompras.setAdapter(null);
        }

        binding = null;

        super.onDestroy();
    }
}