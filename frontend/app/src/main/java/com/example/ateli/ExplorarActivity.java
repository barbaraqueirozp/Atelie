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

public class ExplorarActivity extends AppCompatActivity {

    /** Chave da categoria inicial enviada pela tela principal. */
    public static final String EXTRA_CATEGORIA = "com.example.ateli.EXTRA_CATEGORIA";

    private static final String ESTADO_CATEGORIA = "estado_categoria";

    private ActivityExplorarBinding binding;
    private ObraAdapter adapter;
    private String categoriaAtual = ObraRepositorio.CATEGORIA_TODAS;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityExplorarBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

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
        binding.rvObras.setLayoutManager(new GridLayoutManager(this, 2));
        binding.rvObras.setHasFixedSize(true);
        binding.rvObras.setAdapter(adapter);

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
        outState.putString(ESTADO_CATEGORIA, categoriaAtual);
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

    private void mostrarObras(List<Obra> obras) {
        adapter.atualizarLista(obras);
        binding.txtQuantidade.setText(obras.size() == 1 ? "1 obra" : obras.size() + " obras");

        boolean vazio = obras.isEmpty();
        binding.rvObras.setVisibility(vazio ? View.GONE : View.VISIBLE);
        binding.txtVazio.setVisibility(vazio ? View.VISIBLE : View.GONE);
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
