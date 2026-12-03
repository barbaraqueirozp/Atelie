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
import com.example.ateli.api.HistoricoVendaResponse;
import com.example.ateli.databinding.ActivityDetalheVendaBinding;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class DetalheVendaActivity extends AppCompatActivity {

    public static final String EXTRA_ID_TRANSACAO =
            "com.example.ateli.EXTRA_ID_TRANSACAO_VENDA";

    private ActivityDetalheVendaBinding binding;

    private int idTransacao;
    private int versaoConsulta = 0;

    private final Locale localeBrasil =
            new Locale("pt", "BR");

    private final NumberFormat formatoMoeda =
            NumberFormat.getCurrencyInstance(localeBrasil);

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        if (!Sessao.possuiToken(this)) {

            Toast.makeText(
                    this,
                    "Faça login para acessar suas vendas.",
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
                    "Venda inválida.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        EdgeToEdge.enable(this);

        binding = ActivityDetalheVendaBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        configurarInsets();
        configurarBotoes();
        carregarDetalhes();
    }

    // =========================
    // CONFIGURAÇÃO DA TELA
    // =========================

    private void configurarInsets() {

        int paddingEsquerdo =
                binding.rootDetalheVenda.getPaddingLeft();

        int paddingDireito =
                binding.rootDetalheVenda.getPaddingRight();

        ViewCompat.setOnApplyWindowInsetsListener(
                binding.rootDetalheVenda,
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

    private void configurarBotoes() {

        binding.btnVoltar.setOnClickListener(
                v -> finish()
        );

        binding.btnTentarNovamente.setOnClickListener(
                v -> carregarDetalhes()
        );
    }

    // =========================
    // CONSULTAR API
    // =========================

    private void carregarDetalhes() {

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

        VendaRepositorio.detalharMinhaVenda(
                idTransacao,
                new VendaRepositorio.Resultado<
                        HistoricoVendaResponse>() {

                    @Override
                    public void sucesso(
                            HistoricoVendaResponse venda
                    ) {

                        if (consultaInvalida(consultaAtual)) {
                            return;
                        }

                        if (venda == null
                                || venda.getIdTransacao()
                                != idTransacao) {

                            exibirErro(
                                    "Não foi possível identificar a venda."
                            );

                            return;
                        }

                        preencherDetalhes(venda);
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
    // PREENCHER DETALHES
    // =========================

    private void preencherDetalhes(
            HistoricoVendaResponse venda
    ) {

        binding.txtNumeroPedido.setText(
                "Pedido #" + venda.getIdTransacao()
        );

        binding.txtDataVenda.setText(
                "Realizada em "
                        + formatarData(venda.getDataTransacao())
        );

        binding.txtStatusVenda.setText(
                formatarStatus(venda.getStatus())
        );

        binding.txtTituloObra.setText(
                textoSeguro(
                        venda.getTituloObra(),
                        "Obra sem título"
                )
        );

        binding.txtNomeComprador.setText(
                "Comprador: " + textoSeguro(
                        venda.getNomeComprador(),
                        "Não informado"
                )
        );

        String valor = formatarValor(venda.getValor());

        binding.txtValorObra.setText(valor);
        binding.txtTotalVenda.setText(valor);

        preencherImagem(venda);
        preencherRecebimento(venda);
        preencherPagamento(venda);

        binding.progresso.setVisibility(View.GONE);
        binding.grupoErro.setVisibility(View.GONE);
        binding.scrollDetalhes.setVisibility(View.VISIBLE);
    }

    // =========================
    // IMAGEM DA OBRA
    // =========================

    private void preencherImagem(
            HistoricoVendaResponse venda
    ) {

        Glide.with(this)
                .clear(binding.imgObra);

        binding.imgObra.setImageDrawable(null);

        binding.imgObra.setContentDescription(
                "Imagem da obra " + textoSeguro(
                        venda.getTituloObra(),
                        "sem título"
                )
        );

        String imagem = venda.getImagemCapa();

        if (imagem != null && !imagem.trim().isEmpty()) {

            Glide.with(this)
                    .load(ApiClient.urlCompleta(imagem))
                    .centerCrop()
                    .into(binding.imgObra);
        }
    }

    // =========================
    // ENTREGA OU RETIRADA
    // =========================

    private void preencherRecebimento(
            HistoricoVendaResponse venda
    ) {

        String tipo = venda.getTipoRecebimento();

        boolean entrega =
                "entrega".equalsIgnoreCase(tipo);

        boolean retirada =
                "retirada".equalsIgnoreCase(tipo);

        if (entrega) {

            binding.txtTipoRecebimento.setText(
                    "Entrega pelos Correios"
            );

            binding.txtTituloEndereco.setText(
                    "Endereço de entrega do comprador"
            );

            binding.txtFrete.setText(
                    "A combinar"
            );

            binding.txtOrientacaoRecebimento.setText(
                    "O envio será realizado pelo artista "
                            + "pelos Correios. Combine o frete, "
                            + "o prazo e o rastreamento com "
                            + "o comprador pelo chat, "
                            + "quando disponível. "
                            + "O frete não está incluído "
                            + "no valor da obra."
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
                            + "com o comprador pelo chat, "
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
                    "A modalidade de recebimento "
                            + "não foi informada."
            );
        }

        binding.txtEnderecoCompleto.setText(
                textoSeguro(
                        venda.getEnderecoCompleto(),
                        "Endereço não informado"
                )
        );

        String referencia = venda.getPontoReferencia();

        boolean possuiReferencia =
                entrega
                        && referencia != null
                        && !referencia.trim().isEmpty();

        binding.grupoReferencia.setVisibility(
                possuiReferencia
                        ? View.VISIBLE
                        : View.GONE
        );

        binding.txtPontoReferencia.setText(
                possuiReferencia ? referencia : ""
        );
    }

    // =========================
    // PAGAMENTO
    // =========================

    private void preencherPagamento(
            HistoricoVendaResponse venda
    ) {

        binding.txtFormaPagamento.setText(
                formatarPagamento(
                        venda.getFormaPagamento()
                )
        );

        binding.txtPagamentoSimulado.setVisibility(
                venda.isPagamentoSimulado()
                        ? View.VISIBLE
                        : View.GONE
        );

        String dataFinalizacao =
                venda.getDataFinalizacao();

        boolean possuiData =
                dataFinalizacao != null
                        && !dataFinalizacao.trim().isEmpty();

        binding.grupoDataFinalizacao.setVisibility(
                possuiData
                        ? View.VISIBLE
                        : View.GONE
        );

        binding.txtDataFinalizacao.setText(
                possuiData
                        ? formatarData(dataFinalizacao)
                        : ""
        );
    }

    // =========================
    // FORMATAÇÃO
    // =========================

    private String formatarData(String data) {

        if (data == null || data.trim().isEmpty()) {

            return "Data não informada";
        }

        try {

            LocalDateTime dataHora =
                    LocalDateTime.parse(data);

            DateTimeFormatter formato =
                    DateTimeFormatter.ofPattern(
                            "dd/MM/yyyy 'às' HH:mm",
                            localeBrasil
                    );

            return dataHora.format(formato);

        } catch (Exception e) {

            return "Data não informada";
        }
    }

    private String formatarValor(BigDecimal valor) {

        if (valor == null) {
            return "Valor não informado";
        }

        return formatoMoeda.format(valor);
    }

    private String formatarStatus(String status) {

        if (status == null) {
            return "Status não informado";
        }

        switch (status.trim().toLowerCase(Locale.ROOT)) {

            case "finalizada":
                return "Venda confirmada";

            case "aprovada":
                return "Pagamento aprovado";

            case "pendente":
                return "Venda pendente";

            case "cancelada":
                return "Venda cancelada";

            default:
                return "Status não informado";
        }
    }

    private String formatarPagamento(String pagamento) {

        if (pagamento == null) {
            return "Não informado";
        }

        switch (pagamento.trim().toLowerCase(Locale.ROOT)) {

            case "simulado":
                return "Simulado";

            case "pix":
                return "Pix";

            case "cartao_credito":
                return "Cartão de crédito";

            case "cartao_debito":
                return "Cartão de débito";

            default:
                return "Não informado";
        }
    }

    private String textoSeguro(
            String texto,
            String alternativa
    ) {

        if (texto == null || texto.trim().isEmpty()) {

            return alternativa;
        }

        return texto;
    }

    // =========================
    // ESTADOS DA TELA
    // =========================

    private void exibirCarregamento() {

        binding.scrollDetalhes.setVisibility(View.GONE);

        binding.grupoErro.setVisibility(View.GONE);

        binding.progresso.setVisibility(View.VISIBLE);
    }

    private void exibirErro(String mensagem) {

        binding.progresso.setVisibility(View.GONE);

        binding.scrollDetalhes.setVisibility(View.GONE);

        binding.grupoErro.setVisibility(View.VISIBLE);

        binding.txtErro.setText(
                textoSeguro(
                        mensagem,
                        "Não foi possível carregar "
                                + "os detalhes da venda."
                )
        );
    }

    // =========================
    // ENCERRAMENTO DA ACTIVITY
    // =========================

    @Override
    protected void onDestroy() {

        versaoConsulta++;

        binding = null;

        super.onDestroy();
    }
}