
package com.example.ateli;

import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.ateli.databinding.ActivityObraDetalheBinding;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;

public class ObraDetalheActivity extends AppCompatActivity {

    public static final String EXTRA_OBRA_ID =
            "com.example.ateli.EXTRA_OBRA_ID";

    private static final String TAG_PICKER_VISITA =
            "picker_visita";

    private static final String ESTADO_DATA_VISITA =
            "estado_data_visita";

    private ActivityObraDetalheBinding binding;
    private Obra obra;
    private int obraId;
    private long dataVisitaMillis = -1L;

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

        configurarFavorito();

        ObraRepositorio.buscarPorId(
                obraId,
                new ObraRepositorio.Resultado<Obra>() {

                    @Override
                    public void sucesso(Obra dado) {

                        if (isFinishing() || isDestroyed()) return;

                        obra = dado;

                        preencherTela();
                        atualizarCoracao();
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

        if (savedInstanceState != null) {

            dataVisitaMillis = savedInstanceState.getLong(
                    ESTADO_DATA_VISITA, -1L
            );

            if (dataVisitaMillis != -1L) {
                mostrarDataVisita();
            }
        }

        reconectarDatePicker();

        binding.btnVoltar.setOnClickListener(v -> finish());

        binding.btnAgendarVisita.setOnClickListener(
                v -> abrirDatePicker()
        );
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (binding != null && !isFinishing()) {
            carregarFavoritos();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {

        super.onSaveInstanceState(outState);

        outState.putLong(
                ESTADO_DATA_VISITA,
                dataVisitaMillis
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
    // MATERIAL DATE PICKER
    // =========================

    private void abrirDatePicker() {

        if (getSupportFragmentManager()
                .findFragmentByTag(TAG_PICKER_VISITA) != null) {
            return;
        }

        CalendarConstraints restricoes =
                new CalendarConstraints.Builder()
                        .setStart(
                                MaterialDatePicker.todayInUtcMilliseconds()
                        )
                        .setValidator(
                                DateValidatorPointForward.now()
                        )
                        .build();

        MaterialDatePicker<Long> picker =
                MaterialDatePicker.Builder.datePicker()
                        .setTitleText("Data da visita ao ateliê")
                        .setSelection(
                                dataVisitaMillis != -1L
                                        ? dataVisitaMillis
                                        : MaterialDatePicker.todayInUtcMilliseconds()
                        )
                        .setCalendarConstraints(restricoes)
                        .build();

        picker.addOnPositiveButtonClickListener(
                this::aoEscolherData
        );

        picker.show(
                getSupportFragmentManager(),
                TAG_PICKER_VISITA
        );
    }

    @SuppressWarnings("unchecked")
    private void reconectarDatePicker() {

        Fragment fragment = getSupportFragmentManager()
                .findFragmentByTag(TAG_PICKER_VISITA);

        if (fragment instanceof MaterialDatePicker) {

            ((MaterialDatePicker<Long>) fragment)
                    .addOnPositiveButtonClickListener(
                            this::aoEscolherData
                    );
        }
    }

    private void aoEscolherData(Long selecao) {

        if (selecao == null) return;

        dataVisitaMillis = selecao;

        mostrarDataVisita();

        Toast.makeText(
                this,
                "Visita agendada!",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void mostrarDataVisita() {

        binding.txtDataVisita.setText(
                "Visita marcada para "
                        + Datas.formatarPorExtenso(dataVisitaMillis)
        );

        binding.btnAgendarVisita.setText("Alterar data");
    }
}
