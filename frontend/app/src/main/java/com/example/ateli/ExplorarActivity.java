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
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.ateli.databinding.ActivityExplorarBinding;

import java.util.ArrayList;
import java.util.List;
import java.text.Normalizer;
import java.util.Locale;
import android.content.res.Configuration;
public class ExplorarActivity extends AppCompatActivity {

    /** Chave da categoria inicial enviada pela tela principal. */
    public static final String EXTRA_CATEGORIA = "com.example.ateli.EXTRA_CATEGORIA";
    public static final String EXTRA_EXPLORAR_BRASIL =
            "com.example.ateli.EXTRA_EXPLORAR_BRASIL";

    private static final String ESTADO_CATEGORIA = "estado_categoria";
    private static final String ESTADO_EXPLORAR_BRASIL =
            "estado_explorar_brasil";

    private ActivityExplorarBinding binding;
    private ObraAdapter adapter;
    private String categoriaAtual = ObraRepositorio.CATEGORIA_TODAS;
    private static final String PREFS_LOCALIZACAO = "localizacao_atelie";
    private static final String CHAVE_CIDADE = "cidade_selecionada";

    private String cidadeSelecionada;
    private boolean explorarBrasil = false;
    private List<Obra> obrasRecebidas = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityExplorarBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        cidadeSelecionada = getSharedPreferences(
                PREFS_LOCALIZACAO, MODE_PRIVATE
        ).getString(CHAVE_CIDADE, null);
        if (savedInstanceState != null) {

            explorarBrasil = savedInstanceState.getBoolean(
                    ESTADO_EXPLORAR_BRASIL, false
            );

        } else {

            explorarBrasil = getIntent().getBooleanExtra(
                    EXTRA_EXPLORAR_BRASIL, false
            );
        }
        android.util.Log.d(
                "AtelieModo",
                "Explorar Brasil recebido: " + explorarBrasil
        );

        if (cidadeSelecionada != null && !cidadeSelecionada.isEmpty()) {

            binding.txtLocalizacaoExplorar.setText(
                    "⌖ " + cidadeSelecionada
            );

        } else {

            binding.txtLocalizacaoExplorar.setText(
                    "⌖ Nenhuma cidade selecionada"
            );

            explorarBrasil = true;

            binding.chipLocal.setEnabled(false);
            binding.grupoLocalizacao.check(R.id.chipBrasil);
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Prioridade: estado salvo (rotação) > categoria recebida pela Intent > padrão
        if (savedInstanceState != null) {
            categoriaAtual = savedInstanceState.getString(ESTADO_CATEGORIA, categoriaAtual);
        } else {
            String categoriaRecebida = getIntent().getStringExtra(EXTRA_CATEGORIA);
            if (categoriaRecebida != null) {
                categoriaAtual = categoriaRecebida;
            }
        }

        // RecyclerView em grade de 2 colunas
        adapter = new ObraAdapter(new ArrayList<>(), false, this::abrirDetalhe);
        boolean horizontal =
                getResources().getConfiguration().orientation
                        == Configuration.ORIENTATION_LANDSCAPE;

        int quantidadeColunas = horizontal ? 4 : 2;

        binding.rvObras.setLayoutManager(
                new GridLayoutManager(this, quantidadeColunas)
        );

        binding.rvObras.setHasFixedSize(false);
        binding.rvObras.setNestedScrollingEnabled(false);
        binding.rvObras.setAdapter(adapter);
        binding.grupoLocalizacao.check(
                explorarBrasil ? R.id.chipBrasil : R.id.chipLocal
        );
        binding.grupoLocalizacao.setOnCheckedStateChangeListener(
                (grupo, idsMarcados) -> {

                    if (idsMarcados.isEmpty()) {
                        return;
                    }

                    explorarBrasil =
                            idsMarcados.get(0) == R.id.chipBrasil;

                    atualizarListaPorLocalizacao();
                }
        );

        binding.grupoFiltros.check(chipDaCategoria(categoriaAtual));
        String buscaRecebida = getIntent().getStringExtra("EXTRA_BUSCA");

        if (buscaRecebida != null && !buscaRecebida.trim().isEmpty()) {
            aplicarFiltroPorTexto(buscaRecebida);
        } else {
            aplicarFiltro(categoriaAtual);
        }

        binding.grupoFiltros.setOnCheckedStateChangeListener((grupo, idsMarcados) -> {
            if (!idsMarcados.isEmpty()) {
                aplicarFiltro(categoriaDoChip(idsMarcados.get(0)));
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putString(
                ESTADO_CATEGORIA, categoriaAtual
        );

        outState.putBoolean(
                ESTADO_EXPLORAR_BRASIL, explorarBrasil
        );
    }

    private void aplicarFiltro(String categoria) {
        categoriaAtual = categoria;
        binding.txtCategoria.setText(categoria);
        binding.txtQuantidade.setText("Carregando...");

        ObraRepositorio.listarPorCategoria(categoria, new ObraRepositorio.Resultado<List<Obra>>() {
            @Override
            public void sucesso(List<Obra> obras) {
                // Ignora respostas antigas se a pessoa já trocou de filtro
                if (isFinishing() || isDestroyed() || !categoria.equals(categoriaAtual)) return;
                mostrarObras(obras);
            }

            @Override
            public void erro(String mensagem) {
                if (isFinishing() || isDestroyed()) return;
                mostrarObras(new ArrayList<>());
                Toast.makeText(ExplorarActivity.this, mensagem, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void aplicarFiltroPorTexto(String textoBusca) {
        categoriaAtual = ObraRepositorio.CATEGORIA_TODAS;

        binding.txtCategoria.setText("Busca: \"" + textoBusca + "\"");
        binding.txtQuantidade.setText("Carregando...");

        ObraRepositorio.listarPorCategoria(
                ObraRepositorio.CATEGORIA_TODAS,
                new ObraRepositorio.Resultado<List<Obra>>() {

                    @Override
                    public void sucesso(List<Obra> obras) {
                        if (isFinishing() || isDestroyed()) return;

                        String termo = textoBusca.toLowerCase().trim();
                        List<Obra> filtradas = new ArrayList<>();

                        for (Obra obra : obras) {
                            boolean bateTitulo = obra.getTitulo() != null
                                    && obra.getTitulo().toLowerCase().contains(termo);

                            boolean bateArtista = obra.getArtista() != null
                                    && obra.getArtista().toLowerCase().contains(termo);

                            if (bateTitulo || bateArtista) {
                                filtradas.add(obra);
                            }
                        }

                        mostrarObras(filtradas);
                    }

                    @Override
                    public void erro(String mensagem) {
                        if (isFinishing() || isDestroyed()) return;
                        binding.txtQuantidade.setText("Erro ao buscar obras");
                    }
                }
        );
    }
    private String normalizarTexto(String texto) {

        if (texto == null) {
            return "";
        }

        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }
    private List<Obra> filtrarPorLocalizacao(List<Obra> obras) {

        if (explorarBrasil || cidadeSelecionada == null
                || cidadeSelecionada.isEmpty()) {
            return obras;
        }

        List<Obra> filtradas = new ArrayList<>();

        for (Obra obra : obras) {

            if (obra.getCidade() == null || obra.getEstado() == null) {
                continue;
            }

            String localizacaoObra =
                    obra.getCidade() + ", " + obra.getEstado();

            if (normalizarTexto(localizacaoObra)
                    .equals(normalizarTexto(cidadeSelecionada))) {

                filtradas.add(obra);
            }
        }

        return filtradas;
    }

    private void mostrarObras(List<Obra> obras) {

        obrasRecebidas = new ArrayList<>(obras);

        atualizarListaPorLocalizacao();
    }
    private void atualizarListaPorLocalizacao() {

        List<Obra> obrasFiltradas =
                filtrarPorLocalizacao(obrasRecebidas);

        adapter.atualizarLista(obrasFiltradas);

        binding.txtQuantidade.setText(
                obrasFiltradas.size() == 1
                        ? "1 obra"
                        : obrasFiltradas.size() + " obras"
        );

        boolean vazio = obrasFiltradas.isEmpty();

        binding.rvObras.setVisibility(
                vazio ? View.GONE : View.VISIBLE
        );

        binding.txtVazio.setVisibility(
                vazio ? View.VISIBLE : View.GONE
        );

        if (explorarBrasil) {

            binding.txtSubtitulo.setText(
                    "Obras disponíveis em todo o Brasil."
            );

            binding.txtVazio.setText(
                    "Nenhuma obra encontrada."
            );

        } else {

            binding.txtSubtitulo.setText(
                    "Obras disponíveis em " + cidadeSelecionada + "."
            );

            binding.txtVazio.setText(
                    "Nenhuma obra encontrada em "
                            + cidadeSelecionada + "."
            );
        }
    }

    private void abrirDetalhe(Obra obra) {
        Intent intent = new Intent(this, ObraDetalheActivity.class);
        intent.putExtra(ObraDetalheActivity.EXTRA_OBRA_ID, obra.getId());
        startActivity(intent);
    }

    // if/else em vez de switch: os IDs de recurso não são constantes nas versões novas do Gradle
    private String categoriaDoChip(int idChip) {
        if (idChip == R.id.chipPintura) return ObraRepositorio.PINTURA;
        if (idChip == R.id.chipEscultura) return ObraRepositorio.ESCULTURA;
        if (idChip == R.id.chipFotografia) return ObraRepositorio.FOTOGRAFIA;
        return ObraRepositorio.CATEGORIA_TODAS;
    }

    private int chipDaCategoria(String categoria) {
        if (ObraRepositorio.PINTURA.equals(categoria)) return R.id.chipPintura;
        if (ObraRepositorio.ESCULTURA.equals(categoria)) return R.id.chipEscultura;
        if (ObraRepositorio.FOTOGRAFIA.equals(categoria)) return R.id.chipFotografia;
        return R.id.chipEmAlta;
    }
}
