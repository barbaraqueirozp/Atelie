package com.example.ateli;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.example.ateli.api.ApiClient;
import com.example.ateli.api.HistoricoCompraResponse;
import com.example.ateli.databinding.ActivityDetalheCompraBinding;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class DetalheCompraActivity extends AppCompatActivity {

    public static final String EXTRA_ID_TRANSACAO =
            "com.example.ateli.EXTRA_ID_TRANSACAO";

    private ActivityDetalheCompraBinding binding;

    private int idTransacao;

    private int versaoConsulta = 0;

    private final NumberFormat formatoMoeda =
            NumberFormat.getCurrencyInstance(
                    new Locale("pt", "BR")
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        if (!Sessao.possuiToken(this)) {

            Toast.makeText(
                    this,
                    "Faça login para acessar sua compra.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        idTransacao = getIntent().getIntExtra(
                EXTRA_ID_TRANSACAO,
                -1
        );

        if (idTransacao <= 0) {

            Toast.makeText(
                    this,
                    "Pedido inválido.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        EdgeToEdge.enable(this);

        binding = ActivityDetalheCompraBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        configurarInsets();
        configurarBotoes();
        carregarDetalhes();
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

    // CONFIGURAÇÃO DOS BOTÕES

    private void configurarBotoes() {

        binding.btnVoltar.setOnClickListener(
                v -> finish()
        );

        binding.btnTentarNovamente.setOnClickListener(
                v -> carregarDetalhes()
        );
    }

    // CONSULTAR PEDIDO NA API

    private void carregarDetalhes() {

        if (!Sessao.possuiToken(this)) {
            finish();
            return;
        }

        final int consultaAtual = ++versaoConsulta;

        exibirCarregamento();

        CompraRepositorio.detalharMinhaCompra(
                idTransacao,
                new CompraRepositorio.Resultado<HistoricoCompraResponse>() {

                    @Override
                    public void sucesso(
                            HistoricoCompraResponse compra
                    ) {

                        if (consultaInvalida(consultaAtual)) {
                            return;
                        }

                        if (compra == null
                                || compra.getIdTransacao() != idTransacao) {

                            exibirErro(
                                    "Não foi possível identificar o pedido."
                            );

                            return;
                        }

                        preencherTela(compra);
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

        binding.progresso.setVisibility(View.VISIBLE);

        binding.scrollDetalhes.setVisibility(View.GONE);

        binding.grupoErro.setVisibility(View.GONE);
    }

    // PREENCHER INFORMAÇÕES DO PEDIDO

    private void preencherTela(
            HistoricoCompraResponse compra
    ) {

        binding.txtNumeroPedido.setText(
                "Pedido #" + compra.getIdTransacao()
        );

        binding.txtDataCompra.setText(
                "Realizada em "
                        + formatarData(compra.getDataTransacao())
        );

        binding.txtStatusCompra.setText(
                formatarStatus(compra.getStatus())
        );

        binding.txtTituloObra.setText(
                textoSeguro(
                        compra.getTituloObra(),
                        "Obra adquirida"
                )
        );

        binding.txtNomeArtista.setText(
                textoSeguro(
                        compra.getNomeArtista(),
                        "Artista não informado"
                )
        );

        String valorFormatado =
                formatarValor(compra.getValor());

        binding.txtValorObra.setText(valorFormatado);

        binding.txtTotalCompra.setText(valorFormatado);

        carregarImagem(compra);

        preencherRecebimento(compra);

        preencherPagamento(compra);

        binding.progresso.setVisibility(View.GONE);

        binding.grupoErro.setVisibility(View.GONE);

        binding.scrollDetalhes.setVisibility(View.VISIBLE);
    }

    // IMAGEM DA OBRA

    private void carregarImagem(
            HistoricoCompraResponse compra
    ) {

        Glide.with(this).clear(binding.imgObra);

        binding.imgObra.setImageDrawable(null);

        binding.imgObra.setContentDescription(
                "Imagem de " + textoSeguro(
                        compra.getTituloObra(),
                        "obra adquirida"
                )
        );

        String imagem = compra.getImagemCapa();

        if (possuiTexto(imagem)) {

            Glide.with(this)
                    .load(ApiClient.urlCompleta(imagem))
                    .centerCrop()
                    .into(binding.imgObra);
        }
    }

    // INFORMAÇÕES DE RECEBIMENTO

    private void preencherRecebimento(
            HistoricoCompraResponse compra
    ) {

        String tipo = compra.getTipoRecebimento();

        boolean entrega = "entrega".equalsIgnoreCase(tipo);

        boolean retirada = "retirada".equalsIgnoreCase(tipo);

        binding.txtEnderecoCompleto.setText(
                textoSeguro(
                        compra.getEnderecoCompleto(),
                        "Endereço não informado."
                )
        );

        if (entrega) {

            binding.txtTipoRecebimento.setText(
                    "Entrega pelos Correios"
            );

            binding.txtTituloEndereco.setText(
                    "Endereço de entrega"
            );

            binding.txtFrete.setText(
                    "A combinar"
            );

            binding.txtOrientacaoRecebimento.setText(
                    "O envio será realizado pelo artista pelos Correios. "
                            + "Frete, prazo e rastreamento serão combinados "
                            + "diretamente pelo chat, quando disponível. "
                            + "O frete não está incluído no valor da obra."
            );

        } else if (retirada) {

            binding.txtTipoRecebimento.setText(
                    "Retirada no ateliê"
            );

            binding.txtTituloEndereco.setText(
                    "Endereço do ateliê"
            );

            binding.txtFrete.setText(
                    "Não se aplica"
            );

            binding.txtOrientacaoRecebimento.setText(
                    "Combine a data e o horário da retirada "
                            + "diretamente com o artista pelo chat, "
                            + "quando disponível."
            );

        } else {

            binding.txtTipoRecebimento.setText(
                    "Recebimento não informado"
            );

            binding.txtTituloEndereco.setText(
                    "Endereço"
            );

            binding.txtFrete.setText(
                    "Não informado"
            );

            binding.txtOrientacaoRecebimento.setText(
                    "A modalidade de recebimento não foi informada."
            );
        }

        boolean exibirReferencia =
                entrega && possuiTexto(compra.getPontoReferencia());

        binding.grupoReferencia.setVisibility(
                exibirReferencia
                        ? View.VISIBLE
                        : View.GONE
        );

        binding.txtPontoReferencia.setText(
                exibirReferencia
                        ? compra.getPontoReferencia()
                        : ""
        );
    }

    // INFORMAÇÕES DE PAGAMENTO

    private void preencherPagamento(
            HistoricoCompraResponse compra
    ) {

        binding.txtFormaPagamento.setText(
                formatarPagamento(compra)
        );

        binding.txtPagamentoSimulado.setVisibility(
                compra.isPagamentoSimulado()
                        ? View.VISIBLE
                        : View.GONE
        );

        boolean possuiFinalizacao =
                possuiTexto(compra.getDataFinalizacao());

        binding.grupoDataFinalizacao.setVisibility(
                possuiFinalizacao
                        ? View.VISIBLE
                        : View.GONE
        );

        binding.txtDataFinalizacao.setText(
                possuiFinalizacao
                        ? formatarData(compra.getDataFinalizacao())
                        : ""
        );
    }

    private String formatarPagamento(
            HistoricoCompraResponse compra
    ) {

        if (compra.isPagamentoSimulado()) {
            return "Pagamento simulado";
        }

        String forma = compra.getFormaPagamento();

        if (!possuiTexto(forma)) {
            return "Não informado";
        }

        switch (forma.toLowerCase(Locale.ROOT)) {

            case "simulado":
                return "Pagamento simulado";

            case "pix":
                return "Pix";

            case "cartao_credito":
                return "Cartão de crédito";

            case "cartao_debito":
                return "Cartão de débito";

            default:
                return forma;
        }
    }

    // FORMATAÇÃO DO VALOR

    private String formatarValor(BigDecimal valor) {

        if (valor == null) {
            return "Não informado";
        }

        return formatoMoeda.format(valor);
    }

    // FORMATAÇÃO DA DATA E HORÁRIO

    private String formatarData(String data) {

        if (!possuiTexto(data)) {
            return "Data não informada";
        }

        try {

            LocalDateTime dataHora =
                    LocalDateTime.parse(data);

            DateTimeFormatter formato =
                    DateTimeFormatter.ofPattern(
                            "dd/MM/yyyy 'às' HH:mm"
                    );

            return dataHora.format(formato);

        } catch (Exception e) {

            return "Data não informada";
        }
    }

    // FORMATAÇÃO DO STATUS

    private String formatarStatus(String status) {

        if (!possuiTexto(status)) {
            return "Status não informado";
        }

        switch (status.toLowerCase(Locale.ROOT)) {

            case "finalizada":
                return "Compra confirmada";

            case "aprovada":
                return "Pagamento aprovado";

            case "pendente":
                return "Compra pendente";

            case "cancelada":
                return "Compra cancelada";

            default:
                return "Status não informado";
        }
    }

    // TRATAMENTO DE TEXTOS NULOS

    private boolean possuiTexto(String texto) {

        return texto != null
                && !texto.trim().isEmpty();
    }

    private String textoSeguro(
            String texto,
            String alternativa
    ) {

        return possuiTexto(texto)
                ? texto
                : alternativa;
    }

    // ESTADO DE ERRO

    private void exibirErro(String mensagem) {

        binding.progresso.setVisibility(View.GONE);

        binding.scrollDetalhes.setVisibility(View.GONE);

        binding.grupoErro.setVisibility(View.VISIBLE);

        binding.txtErro.setText(
                textoSeguro(
                        mensagem,
                        "Verifique sua conexão e tente novamente."
                )
        );
    }

    @Override
    protected void onDestroy() {

        versaoConsulta++;

        binding = null;

        super.onDestroy();
    }
}