
package com.example.ateli;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.example.ateli.databinding.ActivityMinhasObrasBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MinhasObrasActivity extends AppCompatActivity {

    private ActivityMinhasObrasBinding binding;
    private MinhasObrasAdapter adapter;

    private final List<Obra> todasObras = new ArrayList<>();

    private String filtroAtual = "todas";

    private boolean processando = false;
    private boolean carregando = false;

    private int versaoCarregamento = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        binding = ActivityMinhasObrasBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(
                binding.getRoot(),
                (view, windowInsets) -> {

                    Insets barras = windowInsets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    view.setPadding(
                            (int) (20 * getResources().getDisplayMetrics().density)
                                    + barras.left,
                            barras.top,
                            (int) (20 * getResources().getDisplayMetrics().density)
                                    + barras.right,
                            barras.bottom
                    );

                    return windowInsets;
                }
        );

        ViewCompat.requestApplyInsets(binding.getRoot());

        if (!Sessao.possuiToken(this)
                || !Sessao.ehVendedor(this)) {

            Toast.makeText(
                    this,
                    "Acesso exclusivo para artistas.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        configurarLista();
        configurarBotoes();
        configurarFiltros();
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (!isFinishing() && adapter != null && !processando) {
            carregarObras();
        }
    }

    private void configurarLista() {

        adapter = new MinhasObrasAdapter(
                new MinhasObrasAdapter.AcoesObra() {

                    @Override
                    public void editar(Obra obra) {
                        editarObra(obra);
                    }

                    @Override
                    public void excluir(Obra obra) {
                        confirmarExclusao(obra);
                    }
                }
        );

        binding.rvObras.setLayoutManager(
                new LinearLayoutManager(this)
        );

        binding.rvObras.setAdapter(adapter);
    }

    private void configurarBotoes() {

        binding.btnVoltar.setOnClickListener(
                v -> finish()
        );

        binding.btnTentarNovamente.setOnClickListener(
                v -> carregarObras()
        );

        binding.btnPublicar.setOnClickListener(v -> {

            if (processando) {
                return;
            }

            if (!Sessao.temAtelie(this)) {

                Toast.makeText(
                        this,
                        "Cadastre seu ateliê antes de publicar.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            startActivity(
                    new Intent(
                            this,
                            PublicarObraActivity.class
                    )
            );
        });
    }

    private void configurarFiltros() {

        binding.grupoFiltros.setOnCheckedStateChangeListener(
                (grupo, ids) -> {

                    if (ids.isEmpty()) {
                        return;
                    }

                    int id = ids.get(0);

                    if (id == R.id.chipDisponiveis) {

                        filtroAtual = "disponivel";

                    } else if (id == R.id.chipVendidas) {

                        filtroAtual = "vendida";

                    } else if (id == R.id.chipReservadas) {

                        filtroAtual = "reservada";

                    } else if (id == R.id.chipEmAnalise) {

                        filtroAtual = "em_analise";

                    } else {

                        filtroAtual = "todas";
                    }

                    if (!carregando
                            && binding.btnTentarNovamente
                            .getVisibility() != View.VISIBLE) {

                        aplicarFiltro();
                    }
                }
        );
    }

    // CARREGAMENTO DAS OBRAS

    private void carregarObras() {

        if (processando || !telaAtiva()) {
            return;
        }

        int versao = ++versaoCarregamento;

        carregando = true;

        binding.progresso.setVisibility(View.VISIBLE);

        binding.grupoEstadoVazio.setVisibility(View.GONE);

        binding.rvObras.setVisibility(View.GONE);

        binding.btnTentarNovamente.setVisibility(View.GONE);

        adapter.setProcessando(true);

        ObraRepositorio.listarMinhasObras(
                new ObraRepositorio.Resultado<List<Obra>>() {

                    @Override
                    public void sucesso(List<Obra> obras) {

                        if (!telaAtiva()
                                || versao != versaoCarregamento) {
                            return;
                        }

                        carregando = false;

                        todasObras.clear();

                        if (obras != null) {
                            todasObras.addAll(obras);
                        }

                        binding.progresso.setVisibility(
                                View.GONE
                        );

                        adapter.setProcessando(false);

                        atualizarContadores();
                        aplicarFiltro();
                    }

                    @Override
                    public void erro(String mensagem) {

                        if (!telaAtiva()
                                || versao != versaoCarregamento) {
                            return;
                        }

                        carregando = false;

                        todasObras.clear();

                        adapter.atualizarLista(todasObras);
                        adapter.setProcessando(false);

                        binding.txtTotalObras.setText("—");
                        binding.txtDisponiveis.setText("—");
                        binding.txtVendidas.setText("—");

                        binding.progresso.setVisibility(
                                View.GONE
                        );

                        mostrarEstadoVazio(mensagem, true);
                    }
                }
        );
    }

    // CONTADORES

    private void atualizarContadores() {

        int total = todasObras.size();
        int disponiveis = 0;
        int vendidas = 0;

        for (Obra obra : todasObras) {

            if ("disponivel".equals(obra.getStatus())) {
                disponiveis++;
            }

            if ("vendida".equals(obra.getStatus())) {
                vendidas++;
            }
        }

        binding.txtTotalObras.setText(
                String.valueOf(total)
        );

        binding.txtDisponiveis.setText(
                String.valueOf(disponiveis)
        );

        binding.txtVendidas.setText(
                String.valueOf(vendidas)
        );
    }

    // FILTRAGEM

    private void aplicarFiltro() {

        List<Obra> filtradas = new ArrayList<>();

        for (Obra obra : todasObras) {

            if ("todas".equals(filtroAtual)
                    || filtroAtual.equals(obra.getStatus())) {

                filtradas.add(obra);
            }
        }

        adapter.atualizarLista(filtradas);

        if (filtradas.isEmpty()) {

            String mensagem;

            if (todasObras.isEmpty()) {

                mensagem = "Você ainda não possui obras publicadas.";

            } else {

                mensagem = "Nenhuma obra encontrada neste filtro.";
            }

            mostrarEstadoVazio(mensagem, false);

        } else {

            binding.grupoEstadoVazio.setVisibility(
                    View.GONE
            );

            binding.rvObras.setVisibility(
                    View.VISIBLE
            );
        }
    }

    private void mostrarEstadoVazio(
            String mensagem,
            boolean permitirNovaTentativa
    ) {

        binding.rvObras.setVisibility(View.GONE);

        binding.grupoEstadoVazio.setVisibility(View.VISIBLE);

        binding.txtEstadoVazio.setText(mensagem);

        binding.btnTentarNovamente.setVisibility(
                permitirNovaTentativa
                        ? View.VISIBLE
                        : View.GONE
        );
    }

    // EDIÇÃO


    private void editarObra(Obra obra) {

        if (processando
                || carregando
                || !obra.podeEditar()) {

            return;
        }

        Intent intent = new Intent(
                this,
                PublicarObraActivity.class
        );

        intent.putExtra(
                PublicarObraActivity.EXTRA_ID_OBRA,
                obra.getId()
        );

        intent.putExtra(
                PublicarObraActivity.EXTRA_TITULO,
                obra.getTitulo()
        );

        intent.putExtra(
                PublicarObraActivity.EXTRA_DESCRICAO,
                obra.getDescricao()
        );

        intent.putExtra(
                PublicarObraActivity.EXTRA_CATEGORIA,
                obra.getCategoria()
        );

        intent.putExtra(
                PublicarObraActivity.EXTRA_PRECO,
                java.math.BigDecimal.valueOf(obra.getPreco())
                        .toPlainString()
        );

        intent.putExtra(
                PublicarObraActivity.EXTRA_DIMENSOES,
                obra.getDimensoes()
        );

        intent.putExtra(
                PublicarObraActivity.EXTRA_IMAGEM,
                obra.getImagemUrl()
        );

        startActivity(intent);
    }

    // EXCLUSÃO

    private void confirmarExclusao(Obra obra) {

        if (processando
                || carregando
                || !obra.podeExcluir()) {
            return;
        }

        new MaterialAlertDialogBuilder(this)

                .setTitle("Excluir obra?")

                .setMessage(
                        "Deseja excluir \""
                                + obra.getTitulo()
                                + "\"?\n\n"
                                + "Ela deixará de aparecer "
                                + "no catálogo e nos favoritos. "
                                + "Esta ação não pode ser "
                                + "desfeita pelo aplicativo."
                )

                .setNegativeButton(
                        "Cancelar",
                        (dialog, which) -> dialog.dismiss()
                )

                .setPositiveButton(
                        "Excluir",
                        (dialog, which) -> excluirObra(obra)
                )

                .show();
    }

    private void excluirObra(Obra obra) {

        if (processando || carregando) {
            return;
        }

        definirProcessamento(true);

        ObraRepositorio.excluirObra(
                obra.getId(),

                new ObraRepositorio.Resultado<Map<String, Object>>() {

                    @Override
                    public void sucesso(Map<String, Object> dado) {

                        if (!telaAtiva()) {
                            return;
                        }

                        definirProcessamento(false);

                        Toast.makeText(
                                MinhasObrasActivity.this,
                                "Obra excluída com sucesso.",
                                Toast.LENGTH_SHORT
                        ).show();

                        carregarObras();
                    }

                    @Override
                    public void erro(String mensagem) {

                        if (!telaAtiva()) {
                            return;
                        }

                        definirProcessamento(false);

                        Toast.makeText(
                                MinhasObrasActivity.this,
                                mensagem,
                                Toast.LENGTH_LONG
                        ).show();

                        carregarObras();
                    }
                }
        );
    }

    private void definirProcessamento(boolean valor) {

        processando = valor;

        adapter.setProcessando(valor);

        binding.btnPublicar.setEnabled(!valor);

        binding.btnTentarNovamente.setEnabled(!valor);

        binding.progresso.setVisibility(
                valor ? View.VISIBLE : View.GONE
        );
    }

    private boolean telaAtiva() {

        return binding != null
                && !isFinishing()
                && !isDestroyed();
    }

    @Override
    protected void onDestroy() {

        versaoCarregamento++;

        if (binding != null) {
            binding.rvObras.setAdapter(null);
        }

        binding = null;

        super.onDestroy();
    }
}
