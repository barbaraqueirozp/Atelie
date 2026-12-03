
package com.example.ateli;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.example.ateli.databinding.ActivityObraDetalheBinding;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

public class ObraDetalheActivity extends AppCompatActivity {

    public static final String EXTRA_OBRA_ID =
            "com.example.ateli.EXTRA_OBRA_ID";

    private ActivityObraDetalheBinding binding;
    private Obra obra;
    private int obraId;
    private final ActivityResultLauncher<Intent> compraLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    resultado -> {

                        if (resultado.getResultCode() == RESULT_OK) {
                            finish();
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        obraId = getIntent().getIntExtra(EXTRA_OBRA_ID, -1);

        if (obraId <= 0) {
            Toast.makeText(
                    this,
                    "Obra não encontrada",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        EdgeToEdge.enable(this);

        binding = ActivityObraDetalheBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(
                binding.main, (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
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

        binding.btnVoltar.setOnClickListener(v -> finish());

        configurarFavorito();
        configurarAgendamento();
        configurarCompra();
        configurarPerguntas();
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (binding != null && !isFinishing()) {
            carregarObra();
            carregarFavoritos();
        }
    }

    // =========================
    // CARREGAR OBRA
    // =========================

    private void carregarObra() {

        obra = null;

        binding.btnComprar.setEnabled(false);
        binding.btnPerguntar.setEnabled(false);
        binding.btnAgendarVisita.setEnabled(false);
        binding.btnFavoritar.setEnabled(false);

        ObraRepositorio.buscarPorId(
                obraId,
                new ObraRepositorio.Resultado<Obra>() {

                    @Override
                    public void sucesso(Obra dado) {

                        if (isFinishing() || isDestroyed()) return;

                        obra = dado;

                        preencherTela();
                        atualizarCoracao();
                        atualizarAgendamento();
                        atualizarCompra();
                        atualizarPerguntas();
                    }

                    @Override
                    public void erro(String mensagem) {

                        if (isFinishing() || isDestroyed()) return;

                        Toast.makeText(
                                ObraDetalheActivity.this,
                                mensagem,
                                Toast.LENGTH_SHORT
                        ).show();

                        finish();
                    }
                }
        );
    }

    private void preencherTela() {

        binding.txtCategoria.setText(obra.getCategoria());
        binding.txtTitulo.setText(obra.getTitulo());
        binding.txtArtista.setText(obra.getArtista());
        binding.txtPreco.setText(obra.getPrecoFormatado());
        binding.txtDescricao.setText(obra.getDescricao());

        binding.imgObra.setBackgroundResource(
                obra.getFundoRes()
        );

        Glide.with(this).clear(binding.imgObra);

        binding.imgObra.setImageDrawable(null);

        if (obra.getImagemUrl() != null) {

            Glide.with(this)
                    .load(obra.getImagemUrl())
                    .into(binding.imgObra);
        }

        binding.imgObra.setContentDescription(
                "Obra " + obra.getTitulo()
        );
    }

    // =========================
    // FAVORITOS
    // =========================

    private void configurarFavorito() {

        binding.btnFavoritar.setEnabled(false);

        binding.btnFavoritar.setOnClickListener(v -> {

            if (obra == null) return;

            if (FavoritosEstado.estaProcessando(
                    this, obraId
            )) return;

            binding.btnFavoritar.setEnabled(false);

            FavoritosEstado.alternar(
                    this,
                    obraId,
                    new FavoritosEstado.Resultado() {

                        @Override
                        public void sucesso() {

                            if (isFinishing() || isDestroyed()) return;

                            atualizarCoracao();
                        }

                        @Override
                        public void erro(String mensagem) {

                            if (isFinishing() || isDestroyed()) return;

                            atualizarCoracao();

                            Toast.makeText(
                                    ObraDetalheActivity.this,
                                    mensagem,
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }
            );
        });
    }

    private void carregarFavoritos() {

        binding.btnFavoritar.setEnabled(false);

        FavoritosEstado.carregar(
                this,
                new FavoritosEstado.Resultado() {

                    @Override
                    public void sucesso() {

                        if (isFinishing() || isDestroyed()) return;

                        atualizarCoracao();
                    }

                    @Override
                    public void erro(String mensagem) {

                        if (isFinishing() || isDestroyed()) return;

                        atualizarCoracao();

                        Toast.makeText(
                                ObraDetalheActivity.this,
                                mensagem,
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );
    }

    private void atualizarCoracao() {

        if (binding == null) return;

        boolean favorito = FavoritosEstado.ehFavorito(
                this, obraId
        );

        binding.btnFavoritar.setImageResource(
                favorito
                        ? R.drawable.ic_coracao_cheio
                        : R.drawable.ic_coracao_vazio
        );

        binding.btnFavoritar.setContentDescription(
                favorito
                        ? "Remover dos favoritos"
                        : "Adicionar aos favoritos"
        );

        binding.btnFavoritar.setEnabled(
                obra != null
                        && "disponivel".equals(obra.getStatus())
                        && FavoritosEstado.estaCarregado(this)
                        && !FavoritosEstado.estaProcessando(
                        this, obraId
                )
        );
    }

    // =========================
    // SISTEMA DE COMPRAS
    // =========================

    private void configurarCompra() {

        binding.btnComprar.setEnabled(false);

        binding.btnComprar.setVisibility(View.GONE);

        binding.txtPagamentoSimulado.setVisibility(View.GONE);

        binding.btnComprar.setOnClickListener(
                v -> abrirCompra()
        );
    }

    private void atualizarCompra() {

        if (obra == null) return;

        boolean propriaObra =
                obra.getIdVendedor() == Sessao.idUsuario(this);

        boolean artistaValido =
                obra.getIdVendedor() > 0;

        boolean disponivel =
                "disponivel".equals(obra.getStatus());

        boolean precoValido =
                !Double.isNaN(obra.getPreco())
                        && !Double.isInfinite(obra.getPreco())
                        && obra.getPreco() > 0;

        boolean podeComprar =
                !propriaObra
                        && artistaValido
                        && disponivel
                        && precoValido;

        binding.btnComprar.setVisibility(
                podeComprar ? View.VISIBLE : View.GONE
        );

        binding.btnComprar.setEnabled(podeComprar);

        binding.txtPagamentoSimulado.setVisibility(
                podeComprar ? View.VISIBLE : View.GONE
        );
    }


    private void abrirCompra() {

        if (obra == null) return;

        if (!Sessao.possuiToken(this)) {

            Toast.makeText(
                    this,
                    "Faça login para comprar uma obra.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (obra.getIdVendedor() == Sessao.idUsuario(this)) {

            Toast.makeText(
                    this,
                    "Você não pode comprar sua própria obra.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (!"disponivel".equals(obra.getStatus())) {

            Toast.makeText(
                    this,
                    "Esta obra não está disponível.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (obra.getIdVendedor() <= 0
                || Double.isNaN(obra.getPreco())
                || Double.isInfinite(obra.getPreco())
                || obra.getPreco() <= 0) {

            Toast.makeText(
                    this,
                    "Não foi possível iniciar a compra.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Intent intent = new Intent(
                this,
                CompraActivity.class
        );

        intent.putExtra(
                CompraActivity.EXTRA_OBRA_ID,
                obra.getId()
        );

        compraLauncher.launch(intent);
    }

    // =========================
    // PERGUNTAS SOBRE A OBRA
    // =========================

    private void configurarPerguntas() {

        binding.btnPerguntar.setEnabled(false);

        binding.btnPerguntar.setVisibility(View.GONE);

        binding.btnPerguntar.setOnClickListener(
                v -> abrirConversa()
        );
    }

    private void atualizarPerguntas() {

        if (obra == null) return;

        boolean propriaObra =
                obra.getIdVendedor() == Sessao.idUsuario(this);

        boolean artistaValido =
                obra.getIdVendedor() > 0;

        boolean disponivel =
                "disponivel".equals(obra.getStatus());

        boolean podePerguntar =
                !propriaObra && artistaValido && disponivel;

        binding.btnPerguntar.setVisibility(
                podePerguntar ? View.VISIBLE : View.GONE
        );

        binding.btnPerguntar.setEnabled(podePerguntar);
    }

    private void abrirConversa() {

        if (obra == null) return;

        if (!Sessao.possuiToken(this)) {

            Toast.makeText(
                    this,
                    "Faça login para conversar com o artista.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (obra.getIdVendedor() == Sessao.idUsuario(this)
                || obra.getIdVendedor() <= 0
                || !"disponivel".equals(obra.getStatus())) {

            return;
        }

        /*
         * TODO: INTEGRAR COM O SISTEMA DE CHAT
         *
         * Dados disponíveis para iniciar a conversa:
         *
         * obra.getId()
         * obra.getIdVendedor()
         * obra.getTitulo()
         * obra.getImagemUrl()
         *
         * Substituir a mensagem abaixo pela navegação
         * para a tela de conversa quando o módulo
         * de chat estiver integrado.
         */

        Toast.makeText(
                this,
                "O chat com o artista estará disponível em breve.",
                Toast.LENGTH_SHORT
        ).show();
    }

    // =========================
    // AGENDAMENTO DE VISITAS
    // =========================

    private void configurarAgendamento() {

        binding.btnAgendarVisita.setEnabled(false);

        binding.btnAgendarVisita.setText("Agendar visita");

        binding.txtDataVisita.setVisibility(View.GONE);

        binding.btnAgendarVisita.setOnClickListener(
                v -> abrirAgendamento()
        );
    }

    private void atualizarAgendamento() {

        if (obra == null) return;

        int idArtista = obra.getIdVendedor();

        boolean propriaObra =
                idArtista == Sessao.idUsuario(this);

        if (propriaObra) {

            binding.btnAgendarVisita.setVisibility(View.GONE);

            binding.txtDataVisita.setVisibility(View.VISIBLE);

            binding.txtDataVisita.setText(
                    "Esta obra pertence ao seu ateliê."
            );

        } else if (idArtista <= 0) {

            binding.btnAgendarVisita.setVisibility(View.GONE);

            binding.txtDataVisita.setVisibility(View.VISIBLE);

            binding.txtDataVisita.setText(
                    "Agendamento indisponível."
            );

        } else {

            binding.btnAgendarVisita.setVisibility(View.VISIBLE);

            binding.btnAgendarVisita.setEnabled(true);

            binding.txtDataVisita.setVisibility(View.GONE);
        }
    }

    private void abrirAgendamento() {

        if (obra == null) return;

        if (!Sessao.possuiToken(this)) {

            Toast.makeText(
                    this,
                    "Faça login para agendar uma visita.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        int idArtista = obra.getIdVendedor();

        if (idArtista <= 0) {

            Toast.makeText(
                    this,
                    "Artista não encontrado.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (idArtista == Sessao.idUsuario(this)) {

            Toast.makeText(
                    this,
                    "Você não pode agendar visitas ao próprio ateliê.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Intent intent = new Intent(
                this,
                AgendarVisitaActivity.class
        );

        intent.putExtra(
                AgendarVisitaActivity.EXTRA_ID_ARTISTA,
                idArtista
        );

        intent.putExtra(
                AgendarVisitaActivity.EXTRA_TITULO_OBRA,
                obra.getTitulo()
        );

        startActivity(intent);
    }
}
