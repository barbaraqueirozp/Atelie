package com.example.ateli;

import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.ateli.databinding.ActivityPerfilPublicoBinding;

import java.util.ArrayList;
import java.util.List;

public class PerfilPublicoActivity extends AppCompatActivity {

    public static final String EXTRA_ID_ARTISTA = "id_artista";
    public static final String EXTRA_NOME_ARTISTA = "nome_artista";
    public static final String EXTRA_NOME_ATELIE = "nome_atelie";
    public static final String EXTRA_ESPECIALIDADE = "especialidade";
    public static final String EXTRA_CIDADE = "cidade";
    public static final String EXTRA_ESTADO = "estado";
    public static final String EXTRA_ACEITA_VISITAS = "aceita_visitas";

    private ActivityPerfilPublicoBinding binding;
    private ObraAdapter adapter;

    private int idArtista;
    private boolean aceitaVisitas;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        idArtista = getIntent().getIntExtra(EXTRA_ID_ARTISTA, -1);

        if (idArtista == -1) {

            Toast.makeText(
                    this,
                    "Artista não encontrado",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        EdgeToEdge.enable(this);

        binding = ActivityPerfilPublicoBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(
                binding.main,
                (v, insets) -> {

                    Insets barras = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            barras.left,
                            barras.top,
                            barras.right,
                            barras.bottom
                    );

                    return insets;
                }
        );

        binding.btnVoltar.setOnClickListener(v -> finish());

        preencherPerfil();

        configurarObras();

        carregarObras();
    }

    // =========================
    // DADOS DO ARTISTA
    // =========================

    private void preencherPerfil() {

        Intent intent = getIntent();

        String nomeArtista = intent.getStringExtra(EXTRA_NOME_ARTISTA);
        String nomeAtelie = intent.getStringExtra(EXTRA_NOME_ATELIE);
        String especialidade = intent.getStringExtra(EXTRA_ESPECIALIDADE);
        String cidade = intent.getStringExtra(EXTRA_CIDADE);
        String estado = intent.getStringExtra(EXTRA_ESTADO);

        aceitaVisitas = intent.getBooleanExtra(
                EXTRA_ACEITA_VISITAS,
                false
        );

        binding.txtNomeArtista.setText(nomeArtista);

        binding.txtNomeAtelie.setText(nomeAtelie);

        binding.txtEspecialidadeArtista.setText(especialidade);

        String localizacao = cidade == null ? "" : cidade;

        if (estado != null && !estado.isEmpty()) {
            localizacao += localizacao.isEmpty() ? estado : ", " + estado;
        }

        binding.txtLocalizacaoArtista.setText(
                localizacao.isEmpty()
                        ? "Localização não informada"
                        : "⌖ " + localizacao
        );

        configurarVisitas();
    }

    // =========================
    // DISPONIBILIDADE DE VISITAS
    // =========================

    private void configurarVisitas() {

        boolean proprioAtelie = idArtista == Sessao.idUsuario(this);

        if (proprioAtelie) {

            binding.txtDisponibilidadeVisitas.setText(
                    "Este é o seu ateliê"
            );

            binding.txtDisponibilidadeVisitas.setTextColor(
                    Color.parseColor("#806C60")
            );

            binding.btnAgendarVisita.setVisibility(View.GONE);

        } else if (aceitaVisitas) {

            binding.txtDisponibilidadeVisitas.setText(
                    "✓ Disponível para visitas"
            );

            binding.txtDisponibilidadeVisitas.setTextColor(
                    Color.parseColor("#527456")
            );

            binding.btnAgendarVisita.setVisibility(View.VISIBLE);

            binding.btnAgendarVisita.setOnClickListener(v -> abrirAgendamento()
            );

        } else {

            binding.txtDisponibilidadeVisitas.setText(
                    "Este ateliê não recebe visitas no momento."
            );

            binding.txtDisponibilidadeVisitas.setTextColor(
                    Color.parseColor("#806C60")
            );

            binding.btnAgendarVisita.setVisibility(View.GONE);
        }
    }

    // =========================
    // OBRAS DO ARTISTA
    // =========================

    private void configurarObras() {

        adapter = new ObraAdapter(
                new ArrayList<>(),
                false,
                this::abrirDetalhe
        );

        boolean horizontal =
                getResources().getConfiguration().orientation
                        == Configuration.ORIENTATION_LANDSCAPE;

        int colunas = horizontal ? 4 : 2;

        binding.rvObrasArtista.setLayoutManager(
                new GridLayoutManager(this, colunas)
        );

        binding.rvObrasArtista.setNestedScrollingEnabled(false);

        binding.rvObrasArtista.setAdapter(adapter);
    }

    private void carregarObras() {

        binding.txtQuantidadeObras.setText("Carregando obras...");

        binding.txtSemObras.setVisibility(View.GONE);

        ObraRepositorio.listarDoVendedor(
                idArtista,
                new ObraRepositorio.Resultado<List<Obra>>() {

                    @Override
                    public void sucesso(List<Obra> obras) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        adapter.atualizarLista(obras);

                        boolean vazio = obras.isEmpty();

                        binding.rvObrasArtista.setVisibility(
                                vazio ? View.GONE : View.VISIBLE
                        );

                        binding.txtSemObras.setVisibility(
                                vazio ? View.VISIBLE : View.GONE
                        );

                        binding.txtSemObras.setText(
                                "Este artista ainda não possui obras disponíveis."
                        );

                        binding.txtQuantidadeObras.setText(
                                obras.size() == 1
                                        ? "1 obra disponível"
                                        : obras.size() + " obras disponíveis"
                        );
                    }

                    @Override
                    public void erro(String mensagem) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        binding.rvObrasArtista.setVisibility(View.GONE);

                        binding.txtQuantidadeObras.setText(
                                "Erro ao carregar obras"
                        );

                        binding.txtSemObras.setVisibility(View.VISIBLE);

                        binding.txtSemObras.setText(mensagem);
                    }
                }
        );
    }

    // =========================
    // NAVEGAÇÃO
    // =========================

    private void abrirDetalhe(Obra obra) {

        Intent intent = new Intent(
                this,
                ObraDetalheActivity.class
        );

        intent.putExtra(
                ObraDetalheActivity.EXTRA_OBRA_ID,
                obra.getId()
        );

        startActivity(intent);
    }
    private void abrirAgendamento() {

        if (idArtista == Sessao.idUsuario(this)) {

            Toast.makeText(
                    this,
                    "Você não pode agendar visitas ao próprio ateliê.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (!aceitaVisitas) {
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

        startActivity(intent);
    }
}