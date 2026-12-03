package com.example.ateli;

import android.content.Intent;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.fragment.app.Fragment;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.recyclerview.widget.GridLayoutManager;

import com.example.ateli.databinding.FragmentExplorarBinding;

import java.util.ArrayList;
import java.util.List;
import java.text.Normalizer;
import java.util.Locale;
import android.content.res.Configuration;
public class ExplorarFragment extends Fragment {

    /** Chave da categoria inicial enviada pela tela principal. */
    public static final String EXTRA_CATEGORIA = "com.example.ateli.EXTRA_CATEGORIA";
    public static final String EXTRA_EXPLORAR_BRASIL =
            "com.example.ateli.EXTRA_EXPLORAR_BRASIL";

    private static final String ESTADO_CATEGORIA = "estado_categoria";
    private static final String ESTADO_EXPLORAR_BRASIL =
            "estado_explorar_brasil";

    private FragmentExplorarBinding binding;
    private ObraAdapter adapter;
    private String categoriaAtual = ObraRepositorio.CATEGORIA_TODAS;
    private static final String PREFS_LOCALIZACAO = "localizacao_atelie";
    private static final String CHAVE_CIDADE = "cidade_selecionada";

    private String cidadeSelecionada;
    private boolean explorarBrasil = false;
    private List<Obra> obrasRecebidas = new ArrayList<>();

    private String buscaAtual;
    private int versaoConsulta;
    private boolean carregando;
    private boolean falha;

    public static ExplorarFragment novo(String categoria, String busca, boolean brasil) {
        ExplorarFragment fragment = new ExplorarFragment();
        Bundle args = new Bundle();
        args.putString(EXTRA_CATEGORIA, categoria);
        args.putString("EXTRA_BUSCA", busca);
        args.putBoolean(EXTRA_EXPLORAR_BRASIL, brasil);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentExplorarBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Bundle args = getArguments() == null ? new Bundle() : getArguments();
        cidadeSelecionada = requireContext().getSharedPreferences(
                PREFS_LOCALIZACAO, Context.MODE_PRIVATE
        ).getString(CHAVE_CIDADE, null);
        if (savedInstanceState != null) {

            explorarBrasil = savedInstanceState.getBoolean(
                    ESTADO_EXPLORAR_BRASIL, false
            );

        } else {

            explorarBrasil = args.getBoolean(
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


        // Prioridade: estado salvo (rotação) > categoria recebida pela Intent > padrão
        if (savedInstanceState != null) {
            categoriaAtual = savedInstanceState.getString(ESTADO_CATEGORIA, categoriaAtual);
        } else {
            String categoriaRecebida = args.getString(EXTRA_CATEGORIA);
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
                new GridLayoutManager(requireContext(), quantidadeColunas)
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
        String buscaRecebida = savedInstanceState != null
                ? savedInstanceState.getString("estado_busca") : args.getString("EXTRA_BUSCA");

        buscaAtual = buscaRecebida != null && !buscaRecebida.trim().isEmpty()
                ? buscaRecebida : null;

        binding.grupoFiltros.setOnCheckedStateChangeListener((grupo, idsMarcados) -> {
            if (!idsMarcados.isEmpty()) {
                aplicarFiltro(categoriaDoChip(idsMarcados.get(0)));
            }
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("estado_busca", buscaAtual);

        outState.putString(
                ESTADO_CATEGORIA, categoriaAtual
        );

        outState.putBoolean(
                ESTADO_EXPLORAR_BRASIL, explorarBrasil
        );
    }

    private void aplicarFiltro(String categoria) {
        buscaAtual = null;
        final int versao = ++versaoConsulta;
        iniciarConsulta();
        categoriaAtual = categoria;
        binding.txtCategoria.setText(categoria);
        binding.txtQuantidade.setText("Carregando...");

        ObraRepositorio.listarPorCategoria(categoria, new ObraRepositorio.Resultado<List<Obra>>() {
            @Override
            public void sucesso(List<Obra> obras) {
                // Ignora respostas antigas se a pessoa já trocou de filtro
                if (!isAdded() || binding == null || versao != versaoConsulta) return;
                mostrarObras(obras);
            }

            @Override
            public void erro(String mensagem) {
                if (!isAdded() || binding == null || versao != versaoConsulta) return;
                mostrarErro();
                Toast.makeText(requireContext(), mensagem, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void aplicarFiltroPorTexto(String textoBusca) {
        buscaAtual = textoBusca;
        final int versao = ++versaoConsulta;
        iniciarConsulta();
        categoriaAtual = ObraRepositorio.CATEGORIA_TODAS;

        binding.txtCategoria.setText("Busca: \"" + textoBusca + "\"");
        binding.txtQuantidade.setText("Carregando...");

        ObraRepositorio.listarPorCategoria(
                ObraRepositorio.CATEGORIA_TODAS,
                new ObraRepositorio.Resultado<List<Obra>>() {

                    @Override
                    public void sucesso(List<Obra> obras) {
                        if (!isAdded() || binding == null || versao != versaoConsulta) return;

                        String termo = normalizarTexto(textoBusca);
                        List<Obra> filtradas = new ArrayList<>();

                        for (Obra obra : obras) {
                            boolean bateTitulo = obra.getTitulo() != null
                                    && normalizarTexto(obra.getTitulo()).contains(termo);

                            boolean bateArtista = obra.getArtista() != null
                                    && normalizarTexto(obra.getArtista()).contains(termo);

                            if (bateTitulo || bateArtista) {
                                filtradas.add(obra);
                            }
                        }

                        mostrarObras(filtradas);
                    }

                    @Override
                    public void erro(String mensagem) {
                        if (!isAdded() || binding == null || versao != versaoConsulta) return;
                        mostrarErro();
                        Toast.makeText(requireContext(), mensagem, Toast.LENGTH_LONG).show();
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

        carregando = false;
        falha = false;
        obrasRecebidas = new ArrayList<>(obras);

        atualizarListaPorLocalizacao();
    }
    private void iniciarConsulta() {
        carregando = true;
        falha = false;
        obrasRecebidas.clear();
        adapter.atualizarLista(new ArrayList<>());
        binding.rvObras.setVisibility(View.GONE);
        binding.txtVazio.setVisibility(View.GONE);
    }

    private void mostrarErro() {
        carregando = false;
        falha = true;
        binding.txtQuantidade.setText("Erro");
        binding.rvObras.setVisibility(View.GONE);
        binding.txtVazio.setText("Não foi possível carregar as obras. Troque o filtro para tentar novamente.");
        binding.txtVazio.setVisibility(View.VISIBLE);
    }

    private void atualizarListaPorLocalizacao() {
        if (binding == null || carregando || falha) return;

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
        Intent intent = new Intent(requireContext(), ObraDetalheActivity.class);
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
    @Override
    public void onDestroyView() {
        versaoConsulta++;
        binding.rvObras.setAdapter(null);
        adapter = null;
        binding = null;
        super.onDestroyView();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding == null || !isAdded()) return;

        // Atualiza as obras disponíveis ao retornar dos detalhes ou da compra.
        if (buscaAtual != null && !buscaAtual.trim().isEmpty()) {
            aplicarFiltroPorTexto(buscaAtual);
        } else {
            aplicarFiltro(categoriaAtual);
        }

        FavoritosEstado.carregar(requireContext(), new FavoritosEstado.Resultado() {
            @Override
            public void sucesso() {
                atualizarCoracoes();
            }

            @Override
            public void erro(String mensagem) {
                if (binding == null || !isAdded()) return;
                atualizarCoracoes();
                Toast.makeText(requireContext(), mensagem, Toast.LENGTH_SHORT).show();
            }
        });
        atualizarCoracoes();
    }

    private void atualizarCoracoes() {
        if (binding == null || !isAdded()) return;
        if (adapter != null) adapter.notifyDataSetChanged();
    }
}

