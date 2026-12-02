
package com.example.ateli;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.ateli.api.FavoritoResponse;
import com.example.ateli.databinding.FragmentFavoritosBinding;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FavoritosFragment extends Fragment {

    private FragmentFavoritosBinding binding;
    private FavoritoAdapter adapter;

    private final List<Obra> favoritas = new ArrayList<>();

    private String cidade = "";
    private String estado = "";

    private boolean carregando = false;
    private boolean removendo = false;
    private boolean falhaCarregamento = false;

    private int versao = 0;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentFavoritosBinding.inflate(
                inflater, container, false
        );

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        configurarLista();
        configurarFiltros();

        binding.btnExplorarObras.setOnClickListener(v -> {

            if (falhaCarregamento) {
                carregarFavoritos();
                return;
            }

            View navExplorar = requireActivity()
                    .findViewById(R.id.navExplorar);

            if (navExplorar != null) {
                navExplorar.performClick();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();

        if (binding != null) {
            carregarLocalizacao();
            carregarFavoritos();
        }
    }

    private void configurarLista() {

        adapter = new FavoritoAdapter(
                new ArrayList<>(),
                this::removerFavorito
        );

        binding.recyclerFavoritos.setLayoutManager(
                new GridLayoutManager(requireContext(), 2)
        );

        binding.recyclerFavoritos.setAdapter(adapter);
    }

    private void configurarFiltros() {

        binding.chipsAlcance.setOnCheckedStateChangeListener(
                (grupo, ids) -> aplicarFiltros()
        );

        binding.chipsTipo.setOnCheckedStateChangeListener(
                (grupo, ids) -> aplicarFiltros()
        );
    }

    private void carregarLocalizacao() {

        String localizacao = requireContext()
                .getSharedPreferences(
                        "localizacao_atelie",
                        Context.MODE_PRIVATE
                )
                .getString("cidade_selecionada", "");

        cidade = "";
        estado = "";

        if (localizacao != null
                && !localizacao.trim().isEmpty()) {

            String[] partes = localizacao.split(",\\s*", 2);

            cidade = partes[0].trim();

            if (partes.length > 1) {
                estado = partes[1].trim();
            }

            binding.txtLocalizacao.setText(localizacao);

        } else {

            binding.txtLocalizacao.setText(
                    "Localização não definida"
            );
        }

        boolean localizacaoValida =
                !cidade.isEmpty() && !estado.isEmpty();

        binding.chipPertoDeMim.setEnabled(localizacaoValida);

        if (!localizacaoValida) {
            binding.chipTodoBrasil.setChecked(true);
        }
    }

    private void carregarFavoritos() {

        if (binding == null || removendo) return;

        final int requisicao = ++versao;

        carregando = true;
        falhaCarregamento = false;

        binding.progressoFavoritos.setVisibility(View.VISIBLE);
        binding.recyclerFavoritos.setVisibility(View.GONE);
        binding.grupoVazio.setVisibility(View.GONE);
        binding.txtContador.setText("...");
        binding.txtObrasDisponiveis.setText(
                "Carregando seus favoritos..."
        );

        FavoritoRepositorio.listar(
                new FavoritoRepositorio.Resultado<List<Obra>>() {

                    @Override
                    public void sucesso(List<Obra> dados) {

                        if (binding == null || requisicao != versao) {
                            return;
                        }

                        carregando = false;

                        favoritas.clear();
                        favoritas.addAll(dados);

                        binding.progressoFavoritos.setVisibility(View.GONE);

                        aplicarFiltros();
                    }

                    @Override
                    public void erro(String mensagem) {

                        if (binding == null || requisicao != versao) {
                            return;
                        }

                        carregando = false;
                        falhaCarregamento = true;

                        favoritas.clear();
                        adapter.atualizarLista(new ArrayList<>());

                        binding.progressoFavoritos.setVisibility(View.GONE);
                        binding.recyclerFavoritos.setVisibility(View.GONE);
                        binding.grupoVazio.setVisibility(View.VISIBLE);

                        binding.txtContador.setText("—");
                        binding.txtObrasDisponiveis.setText(
                                "Não foi possível carregar os favoritos"
                        );

                        binding.txtEstadoVazio.setText(mensagem);
                        binding.btnExplorarObras.setText("Tentar novamente");
                    }
                });
    }

    private void aplicarFiltros() {

        if (binding == null
                || adapter == null
                || carregando
                || falhaCarregamento) {
            return;
        }

        boolean pertoDeMim =
                binding.chipPertoDeMim.isChecked();

        String categoria = categoriaSelecionada();

        List<Obra> filtradas = new ArrayList<>();

        for (Obra obra : favoritas) {

            boolean correspondeCategoria =
                    categoria == null
                            || normalizar(categoria).equals(
                            normalizar(obra.getCategoria())
                    );

            boolean correspondeLocalizacao =
                    !pertoDeMim
                            || (
                            !cidade.isEmpty()
                                    && !estado.isEmpty()
                                    && normalizar(cidade).equals(
                                    normalizar(obra.getCidade())
                            )
                                    && normalizar(estado).equals(
                                    normalizar(obra.getEstado())
                            )
                    );

            if (correspondeCategoria
                    && correspondeLocalizacao) {

                filtradas.add(obra);
            }
        }

        adapter.atualizarLista(filtradas);

        int quantidade = filtradas.size();

        binding.txtContador.setText(
                quantidade + (quantidade == 1 ? " obra" : " obras")
        );

        binding.txtObrasDisponiveis.setText(
                pertoDeMim
                        ? "Obras favoritas em " + cidade + ", " + estado
                        : "Obras favoritas de todo o Brasil"
        );

        boolean vazio = filtradas.isEmpty();

        binding.recyclerFavoritos.setVisibility(
                vazio ? View.GONE : View.VISIBLE
        );

        binding.grupoVazio.setVisibility(
                vazio ? View.VISIBLE : View.GONE
        );

        binding.btnExplorarObras.setText("Explorar obras");

        binding.txtEstadoVazio.setText(
                favoritas.isEmpty()
                        ? "Você ainda não possui favoritos"
                        : "Nenhuma obra corresponde aos filtros"
        );
    }

    private String categoriaSelecionada() {

        int id = binding.chipsTipo.getCheckedChipId();

        if (id == R.id.chipPintura) {
            return ObraRepositorio.PINTURA;
        }

        if (id == R.id.chipEscultura) {
            return ObraRepositorio.ESCULTURA;
        }

        if (id == R.id.chipFotografia) {
            return ObraRepositorio.FOTOGRAFIA;
        }

        if (id == R.id.chipDigital) {
            return ObraRepositorio.DIGITAL;
        }

        return null;
    }

    private void removerFavorito(Obra obra) {

        if (binding == null || removendo || carregando) {
            return;
        }

        removendo = true;

        final int requisicao = versao;

        FavoritoRepositorio.remover(
                obra.getId(),
                new FavoritoRepositorio.Resultado<FavoritoResponse>() {

                    @Override
                    public void sucesso(FavoritoResponse resposta) {

                        if (binding == null || requisicao != versao) {
                            return;
                        }

                        removendo = false;

                        favoritas.removeIf(
                                item -> item.getId() == obra.getId()
                        );

                        aplicarFiltros();

                        Toast.makeText(
                                requireContext(),
                                "Obra removida dos favoritos",
                                Toast.LENGTH_SHORT
                        ).show();
                    }

                    @Override
                    public void erro(String mensagem) {

                        if (binding == null || requisicao != versao) {
                            return;
                        }

                        removendo = false;

                        Toast.makeText(
                                requireContext(),
                                mensagem,
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private String normalizar(String texto) {

        if (texto == null) return "";

        return Normalizer.normalize(
                        texto.trim(),
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    @Override
    public void onDestroyView() {

        versao++;

        carregando = false;
        removendo = false;
        falhaCarregamento = false;

        binding.recyclerFavoritos.setAdapter(null);

        adapter = null;
        binding = null;

        super.onDestroyView();
    }
}
