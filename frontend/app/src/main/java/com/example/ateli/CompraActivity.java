package com.example.ateli;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.example.ateli.api.CompraRequest;
import com.example.ateli.api.CompraResponse;
import com.example.ateli.databinding.ActivityCompraBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public class CompraActivity extends AppCompatActivity {

    public static final String EXTRA_OBRA_ID =
            "com.example.ateli.COMPRA_OBRA_ID";

    private ActivityCompraBinding binding;

    private Obra obra;
    private int obraId;

    private String tipoRecebimento = "entrega";

    private boolean processandoCompra = false;
    private boolean compraConcluida = false;
    private boolean resultadoIndefinido = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        if (!Sessao.possuiToken(this)) {

            Toast.makeText(
                    this,
                    "Faça login para realizar uma compra.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        obraId = getIntent().getIntExtra(EXTRA_OBRA_ID, -1);

        if (obraId <= 0) {

            Toast.makeText(
                    this,
                    "Obra não encontrada.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        EdgeToEdge.enable(this);

        binding = ActivityCompraBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(
                binding.main, (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                                    | WindowInsetsCompat.Type.ime()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );

        binding.btnVoltar.setOnClickListener(v -> voltar());

        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {

                    @Override
                    public void handleOnBackPressed() {
                        voltar();
                    }
                }
        );

        configurarRecebimento();
        configurarConfirmacao();
        carregarObra();
    }

    private void voltar() {

        if (processandoCompra) {

            Toast.makeText(
                    this,
                    "Aguarde a confirmação da compra.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        finish();
    }

    // =========================
    // CARREGAMENTO DA OBRA
    // =========================

    private void carregarObra() {

        obra = null;

        binding.progressoCompra.setVisibility(View.VISIBLE);
        binding.btnConfirmarCompra.setEnabled(false);

        ocultarErro();

        ObraRepositorio.buscarPorId(
                obraId,
                new ObraRepositorio.Resultado<Obra>() {

                    @Override
                    public void sucesso(Obra dado) {

                        if (isFinishing() || isDestroyed()) return;

                        binding.progressoCompra.setVisibility(
                                View.GONE
                        );

                        obra = dado;

                        preencherObra();
                        validarDisponibilidade();
                    }

                    @Override
                    public void erro(String mensagem) {

                        if (isFinishing() || isDestroyed()) return;

                        binding.progressoCompra.setVisibility(
                                View.GONE
                        );

                        exibirErro(mensagem);
                    }
                }
        );
    }

    private void preencherObra() {

        binding.txtTituloObra.setText(obra.getTitulo());
        binding.txtArtista.setText(obra.getArtista());

        binding.txtPrecoObra.setText(
                obra.getPrecoFormatado()
        );

        binding.txtSubtotal.setText(
                obra.getPrecoFormatado()
        );

        binding.txtTotal.setText(
                obra.getPrecoFormatado()
        );

        atualizarTextoFrete();

        Glide.with(this).clear(binding.imgObra);

        binding.imgObra.setImageDrawable(null);

        binding.imgObra.setBackgroundResource(
                obra.getFundoRes()
        );

        binding.imgObra.setContentDescription(
                "Obra " + obra.getTitulo()
        );

        if (obra.getImagemUrl() != null) {

            Glide.with(this)
                    .load(obra.getImagemUrl())
                    .into(binding.imgObra);
        }
    }

    // =========================
    // DISPONIBILIDADE
    // =========================

    private boolean validarDisponibilidade() {

        binding.btnConfirmarCompra.setEnabled(false);

        if (obra == null
                || processandoCompra
                || compraConcluida
                || resultadoIndefinido) {

            return false;
        }

        if (!Sessao.possuiToken(this)) {

            exibirErro("Sua sessão expirou.");
            return false;
        }

        if (obra.getIdVendedor() <= 0) {

            exibirErro("Artista não encontrado.");
            return false;
        }

        if (obra.getIdVendedor() == Sessao.idUsuario(this)) {

            exibirErro(
                    "Você não pode comprar sua própria obra."
            );

            return false;
        }

        if (!"disponivel".equals(obra.getStatus())) {

            exibirErro(
                    "Esta obra não está mais disponível."
            );

            return false;
        }

        if (Double.isNaN(obra.getPreco())
                || Double.isInfinite(obra.getPreco())
                || obra.getPreco() <= 0) {

            exibirErro("Valor da obra inválido.");
            return false;
        }

        binding.btnConfirmarCompra.setEnabled(true);

        return true;
    }

    // =========================
    // FORMA DE RECEBIMENTO
    // =========================

    private void configurarRecebimento() {

        binding.grupoRecebimento.check(R.id.radioEntrega);

        atualizarRecebimento();

        binding.grupoRecebimento.setOnCheckedChangeListener(
                (grupo, checkedId) -> {

                    if (checkedId == R.id.radioRetirada) {

                        tipoRecebimento = "retirada";

                    } else {

                        tipoRecebimento = "entrega";
                    }

                    atualizarRecebimento();
                }
        );
    }

    private void atualizarRecebimento() {

        boolean entrega =
                "entrega".equals(tipoRecebimento);

        binding.secaoEndereco.setVisibility(
                entrega ? View.VISIBLE : View.GONE
        );

        binding.cardRetirada.setVisibility(
                entrega ? View.GONE : View.VISIBLE
        );

        atualizarTextoFrete();

        binding.layoutEndereco.setError(null);
        binding.layoutReferencia.setError(null);
    }

    private void atualizarTextoFrete() {
        binding.txtFrete.setText(
                "entrega".equals(tipoRecebimento)
                        ? "A combinar"
                        : "Não se aplica"
        );
    }

    // =========================
    // VALIDAÇÃO DO ENDEREÇO
    // =========================

    private String obterEndereco() {

        if (binding.editEndereco.getText() == null) {
            return "";
        }

        return binding.editEndereco
                .getText()
                .toString()
                .trim();
    }

    private String obterReferencia() {

        if (binding.editReferencia.getText() == null) {
            return "";
        }

        return binding.editReferencia
                .getText()
                .toString()
                .trim();
    }

    private boolean validarEndereco() {

        binding.layoutEndereco.setError(null);
        binding.layoutReferencia.setError(null);

        if ("retirada".equals(tipoRecebimento)) {
            return true;
        }

        String endereco = obterEndereco();

        if (endereco.length() < 10) {

            binding.layoutEndereco.setError(
                    "Informe um endereço completo."
            );

            binding.editEndereco.requestFocus();

            return false;
        }

        if (endereco.length() > 500) {

            binding.layoutEndereco.setError(
                    "O endereço deve ter até 500 caracteres."
            );

            return false;
        }

        if (obterReferencia().length() > 200) {

            binding.layoutReferencia.setError(
                    "Informe até 200 caracteres."
            );

            return false;
        }

        return true;
    }

    // =========================
    // CONFIRMAÇÃO
    // =========================

    private void configurarConfirmacao() {

        binding.btnConfirmarCompra.setEnabled(false);

        binding.btnConfirmarCompra.setOnClickListener(v -> {

            if (processandoCompra
                    || compraConcluida
                    || resultadoIndefinido) return;

            ocultarErro();

            if (!validarDisponibilidade()) return;
            if (!validarEndereco()) return;

            abrirConfirmacao();
        });
    }

    private void abrirConfirmacao() {

        boolean entrega =
                "entrega".equals(tipoRecebimento);

        String endereco = entrega
                ? obterEndereco()
                : null;

        String referencia = entrega
                ? obterReferencia()
                : null;

        BigDecimal valorEsperado =
                BigDecimal.valueOf(obra.getPreco());

        CompraRequest dados = new CompraRequest(
                obra.getId(),
                tipoRecebimento,
                endereco,
                referencia,
                valorEsperado
        );

        String recebimento = entrega
                ? "Entrega pelos Correios"
                : "Retirada no ateliê";

        String mensagem =
                "Obra: " + obra.getTitulo()
                        + "\n\nArtista: " + obra.getArtista()
                        + "\n\nRecebimento: " + recebimento
                        + (entrega
                        ? "\n\nEndereço: " + endereco
                        : "")
                        + "\n\nTotal da obra: " + obra.getPrecoFormatado()
                        + (entrega
                        ? "\n\nFrete não incluído. Combine frete, prazo e rastreamento com o artista pelo chat, quando disponível."
                        : "\n\nCombine a data e o horário da retirada com o artista pelo chat, quando disponível.")
                        + "\n\nEsta compra é simulada. "
                        + "Nenhuma cobrança real será realizada.";

        new MaterialAlertDialogBuilder(this)
                .setTitle("Confirmar compra?")
                .setMessage(mensagem)
                .setNegativeButton("Voltar", null)
                .setPositiveButton(
                        "Confirmar",
                        (dialog, which) -> enviarCompra(dados)
                )
                .show();
    }

    // =========================
    // ENVIO PARA A API
    // =========================

    private void enviarCompra(CompraRequest dados) {

        if (!validarDisponibilidade()) return;

        ocultarErro();

        definirProcessamento(true);

        CompraRepositorio.comprar(
                dados,
                new CompraRepositorio.Resultado<CompraResponse>() {

                    @Override
                    public void sucesso(CompraResponse resposta) {

                        if (isFinishing() || isDestroyed()) return;

                        compraConcluida = true;

                        definirProcessamento(false);

                        setResult(RESULT_OK);

                        exibirCompraConfirmada(resposta);
                    }

                    @Override
                    public void erro(String mensagem) {

                        if (isFinishing() || isDestroyed()) return;

                        resultadoIndefinido = true;

                        definirProcessamento(false);

                        exibirErro(mensagem);

                        new MaterialAlertDialogBuilder(
                                CompraActivity.this
                        )
                                .setTitle("Compra não confirmada na tela")
                                .setMessage(
                                        mensagem
                                                + "\n\nConfira o estado da obra "
                                                + "antes de tentar novamente."
                                )
                                .setCancelable(false)
                                .setPositiveButton(
                                        "Voltar",
                                        (dialog, which) -> finish()
                                )
                                .show();
                    }
                }
        );
    }

    // =========================
    // CONTROLE DO PROCESSAMENTO
    // =========================

    private void definirProcessamento(boolean processando) {

        processandoCompra = processando;

        boolean liberar =
                !processando
                        && !compraConcluida
                        && !resultadoIndefinido;

        binding.progressoCompra.setVisibility(
                processando ? View.VISIBLE : View.GONE
        );

        binding.btnVoltar.setEnabled(!processando);

        binding.btnConfirmarCompra.setEnabled(false);

        binding.radioEntrega.setEnabled(liberar);
        binding.radioRetirada.setEnabled(liberar);

        binding.editEndereco.setEnabled(liberar);
        binding.editReferencia.setEnabled(liberar);

        if (processando) {

            binding.btnConfirmarCompra.setText(
                    "Processando compra..."
            );

        } else if (compraConcluida) {

            binding.btnConfirmarCompra.setText(
                    "Compra confirmada"
            );

        } else if (resultadoIndefinido) {

            binding.btnConfirmarCompra.setText(
                    "Verifique o pedido"
            );

        } else {

            binding.btnConfirmarCompra.setText(
                    "Confirmar compra"
            );

            validarDisponibilidade();
        }
    }

    // =========================
    // COMPRA CONFIRMADA
    // =========================

    private void exibirCompraConfirmada(
            CompraResponse resposta
    ) {

        NumberFormat moeda = NumberFormat.getCurrencyInstance(
                new Locale("pt", "BR")
        );

        String valor = resposta.getValor() != null
                ? moeda.format(resposta.getValor())
                : obra.getPrecoFormatado();

        boolean retirada = "retirada".equals(resposta.getTipoRecebimento());

        String recebimento = retirada
                ? "Retirada no ateliê"
                : "Entrega pelos Correios";

        String endereco = resposta.getEnderecoCompleto();

        String mensagem =
                "Pedido #" + resposta.getIdTransacao()
                        + "\n\nObra: " + resposta.getTituloObra()
                        + "\n\nValor da obra: " + valor
                        + "\n\nRecebimento: " + recebimento
                        + (endereco != null
                        ? "\n\nEndereço: " + endereco
                        : "")
                        + (retirada
                        ? "\n\nCombine a data e o horário da retirada com o artista pelo chat, quando disponível."
                        : "\n\nO envio será realizado pelo artista. Combine frete, prazo e rastreamento pelo chat, quando disponível. O frete não está incluído no valor da obra.")
                        + "\n\nPagamento simulado aprovado."
                        + "\nNenhuma cobrança real foi realizada.";

        new MaterialAlertDialogBuilder(this)
                .setTitle("Compra confirmada!")
                .setMessage(mensagem)
                .setCancelable(false)
                .setPositiveButton(
                        "Concluir",
                        (dialog, which) -> finish()
                )
                .show();
    }

    // =========================
    // MENSAGENS DE ERRO
    // =========================

    private void exibirErro(String mensagem) {

        binding.txtErroCompra.setText(mensagem);

        binding.txtErroCompra.setVisibility(
                View.VISIBLE
        );
    }

    private void ocultarErro() {

        binding.txtErroCompra.setText("");

        binding.txtErroCompra.setVisibility(
                View.GONE
        );
    }
}
