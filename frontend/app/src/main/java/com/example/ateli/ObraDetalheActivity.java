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

public class ObraDetalheActivity extends AppCompatActivity {

    public static final String EXTRA_OBRA_ID =
            "com.example.ateli.EXTRA_OBRA_ID";

    private ActivityObraDetalheBinding binding;
    private Obra obra;
    private int obraId;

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
        carregarObra();
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (binding != null && !isFinishing()) {
            carregarFavoritos();
        }
    }

    // =========================
    // CARREGAR OBRA
    // =========================

    private void carregarObra() {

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
                        && FavoritosEstado.estaCarregado(this)
                        && !FavoritosEstado.estaProcessando(
                        this, obraId
                )
        );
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