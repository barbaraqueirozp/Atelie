package com.example.ateli;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.ateli.api.ApiClient;
import com.example.ateli.api.PerfilResponse;
import com.example.ateli.databinding.FragmentPerfilBinding;
import com.example.ateli.databinding.ItemMenuPerfilBinding;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Perfil do usuário logado, com duas interfaces:
 *  - ARTISTA (vendedor): contadores, menu, minhas obras e publicar;
 *  - COMPRADOR: menu com compras, favoritas, notificações, conversas e configurações.
 */
public class PerfilFragment extends Fragment {

    private FragmentPerfilBinding binding;
    private ObraAdapter adapter;
    private int idUsuario;

    private long versaoPerfil;
    private PerfilResponse perfilAtual;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPerfilBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        idUsuario = Sessao.idUsuario(requireContext());
        if (idUsuario == -1) {
            irParaLogin();
            return;
        }

        adapter = new ObraAdapter(new ArrayList<>(), false, this::abrirDetalhe);
        binding.rvMinhasObras.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.rvMinhasObras.setAdapter(adapter);

        configurarMenu();

        binding.btnVoltar.setVisibility(View.GONE);
        binding.btnSair.setOnClickListener(v -> {
            Sessao.sair(requireContext());
            irParaLogin();
        });
        binding.btnPublicar.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), PublicarObraActivity.class)));
        binding.btnGerenciarObras.setOnClickListener(v ->
                startActivity(new Intent(
                        requireContext(),
                        MinhasObrasActivity.class
                )));
        binding.btnCadastrarAtelie.setOnClickListener(v -> abrirCadastroAtelie());
        binding.btnVerComoCliente.setOnClickListener(v ->
                abrirMeuPerfilPublico());

        // Mostra a interface certa com o que está salvo; a API confirma em seguida
        mostrarNome(Sessao.nome(requireContext()));
        aplicarTipoDeConta(Sessao.ehVendedor(requireContext()), Sessao.temAtelie(requireContext()));
    }

    @Override
    public void onResume() {
        super.onResume();
        // Recarrega sempre que a tela aparece (ex.: depois de publicar, vender ou cadastrar o ateliê)
        if (binding != null && idUsuario != -1) {
            carregarPerfil();
        }
    }

    // =========================
    // MENU
    // =========================

    private void configurarMenu() {
        item(binding.menuAtelie, "🎨", "Meu ateliê", "Endereço, especialidade e visitas",
                v -> abrirCadastroAtelie());
        item(binding.menuVendas, "💰", "Minhas vendas",
                "Acompanhe suas obras vendidas",
                v -> startActivity(new Intent(
                        requireContext(),
                        MinhasVendasActivity.class
                )));
        item(binding.menuCompras, "🛍", "Minhas compras", "Obras que você comprou",
                v -> startActivity(new Intent(requireContext(), MinhasComprasActivity.class)));
        item(binding.menuFavoritas, "♡", "Favoritas", "Obras que você marcou com coração",
                v -> emBreve("Favoritas", "♡", "As obras que você favoritar vão aparecer aqui."));
        item(binding.menuVisitas, "📅", "Visitas",
                "Acompanhe seus agendamentos",
                v -> startActivity(
                        new Intent(requireContext(), VisitasActivity.class)
                ));
        item(binding.menuNotificacoes, "🔔", "Notificações", "Acompanhe seus avisos",
                v -> startActivity(new Intent(
                        requireContext(),
                        NotificacoesActivity.class
                )));
        item(
        binding.menuConversas,
        "💬",
        "Conversas",
        "Acesse suas mensagens",
        v -> startActivity(
                new Intent(
                        requireContext(),
                        ConversasActivity.class
                )
        )
);
        item(binding.menuConfiguracoes, "⚙", "Configurações da conta", "Dados pessoais, senha e privacidade",
                v -> emBreve("Configurações", "⚙", "Edite seus dados, altere a senha e gerencie sua conta."));
        item(binding.menuVender, "✦", "Quero vender minhas obras", "Cadastre seu ateliê e comece a vender",
                v -> abrirCadastroAtelie());
    }

    private void item(ItemMenuPerfilBinding item, String icone, String titulo, String descricao,
                      View.OnClickListener acao) {
        item.txtIcone.setText(icone);
        item.txtTituloMenu.setText(titulo);
        item.txtDescricaoMenu.setText(descricao);
        item.getRoot().setOnClickListener(acao);
    }

    /** Mostra ou esconde as partes da tela conforme o tipo de conta. */
    private void aplicarTipoDeConta(boolean vendedor, boolean temAtelie) {
        // Artista
        binding.grupoEstatisticas.setVisibility(vendedor ? View.VISIBLE : View.GONE);
        binding.secaoObras.setVisibility(vendedor && temAtelie ? View.VISIBLE : View.GONE);
        binding.cardSemAtelie.setVisibility(vendedor && !temAtelie ? View.VISIBLE : View.GONE);
        binding.menuAtelie.getRoot().setVisibility(vendedor && temAtelie ? View.VISIBLE : View.GONE);

        binding.menuVendas.getRoot().setVisibility(vendedor ? View.VISIBLE : View.GONE);

        // Compras disponíveis para artistas e compradores
        binding.menuCompras.getRoot().setVisibility(View.VISIBLE);

        // Comprador
        binding.menuFavoritas.getRoot().setVisibility(vendedor ? View.GONE : View.VISIBLE);
        binding.menuVender.getRoot().setVisibility(vendedor ? View.GONE : View.VISIBLE);

        // Notificações, Conversas e Configurações aparecem para os dois
    }

    // =========================
    // DADOS
    // =========================

    private void carregarPerfil() {
        final long versao = ++versaoPerfil;
        ApiClient.get().buscarPerfil(idUsuario).enqueue(new Callback<PerfilResponse>() {
            @Override
            public void onResponse(@NonNull Call<PerfilResponse> call,
                                   @NonNull Response<PerfilResponse> resposta) {
                if (!isAdded() || binding == null || versao != versaoPerfil) return;
                if (!resposta.isSuccessful() || resposta.body() == null) {
                    Toast.makeText(requireContext(),
                            ApiClient.mensagemDeErro(resposta, "Erro ao carregar o perfil"),
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                PerfilResponse perfil = resposta.body();
                perfilAtual = perfil;
                boolean vendedor = Sessao.VENDEDOR.equals(perfil.tipoConta);

                mostrarNome(perfil.nomeCompleto);
                aplicarTipoDeConta(vendedor, perfil.temAtelie);
                String local = perfil.cidade + " · " + perfil.estado;

                if (vendedor && perfil.temAtelie) {
                    Sessao.virouVendedor(requireContext()); // mantém a sessão em dia
                    binding.txtSubtitulo.setText(perfil.nomeAtelie + "\n" + perfil.especialidade + " · " + local);
                    binding.txtObrasAVenda.setText(String.valueOf(perfil.obrasAVenda));
                    binding.txtAcervo.setText(String.valueOf(perfil.acervoTotal));
                    carregarObras(versao);
                } else if (vendedor) {
                    binding.txtSubtitulo.setText("Artista · " + local);
                    binding.txtObrasAVenda.setText(String.valueOf(perfil.obrasAVenda));
                    binding.txtAcervo.setText(String.valueOf(perfil.acervoTotal));
                } else {
                    binding.txtSubtitulo.setText("Colecionador(a) · " + local);
                }
            }

            @Override
            public void onFailure(@NonNull Call<PerfilResponse> call, @NonNull Throwable t) {
                if (!isAdded() || binding == null || versao != versaoPerfil) return;
                Toast.makeText(requireContext(), "Sem conexão com o servidor",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void carregarObras(long versao) {
        ObraRepositorio.listarDoVendedor(idUsuario, new ObraRepositorio.Resultado<List<Obra>>() {
            @Override
            public void sucesso(List<Obra> obras) {
                if (!isAdded() || binding == null || versao != versaoPerfil) return;
                adapter.atualizarLista(obras);
                boolean vazio = obras.isEmpty();
                binding.rvMinhasObras.setVisibility(vazio ? View.GONE : View.VISIBLE);
                binding.txtSemObras.setVisibility(vazio ? View.VISIBLE : View.GONE);
            }

            @Override
            public void erro(String mensagem) {
                // O erro de conexão já é avisado por carregarPerfil()
            }
        });
    }

    /** Nome completo no cartão e as iniciais no círculo (ex.: "Marina Duarte" → "MD"). */
    private void mostrarNome(String nome) {
        if (nome == null) nome = "";
        binding.txtNome.setText(nome);

        String[] partes = nome.trim().split("\\s+");
        StringBuilder iniciais = new StringBuilder();
        if (partes.length > 0 && !partes[0].isEmpty()) iniciais.append(partes[0].charAt(0));
        if (partes.length > 1) iniciais.append(partes[partes.length - 1].charAt(0));
        binding.txtIniciais.setText(iniciais.toString().toUpperCase());
    }

    // =========================
    // NAVEGAÇÃO
    // =========================

    private void abrirDetalhe(Obra obra) {
        Intent intent = new Intent(requireContext(), ObraDetalheActivity.class);
        intent.putExtra(ObraDetalheActivity.EXTRA_OBRA_ID, obra.getId());
        startActivity(intent);
    }

    private void abrirCadastroAtelie() {
        startActivity(new Intent(requireContext(), CadastroAtelieActivity.class));
    }

    private void emBreve(String titulo, String icone, String descricao) {
        startActivity(EmBreveActivity.criar(requireContext(), titulo, icone, descricao));
    }

    /** Abre o Login e apaga as telas anteriores (o "voltar" não retorna ao app logado). */
    private void irParaLogin() {
        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }
    @Override
    public void onDestroyView() {
        versaoPerfil++;
        if (binding != null) binding.rvMinhasObras.setAdapter(null);
        adapter = null;
        binding = null;
        super.onDestroyView();
    }
    private void abrirMeuPerfilPublico() {

        if (perfilAtual == null) {
            Toast.makeText(
                    requireContext(),
                    "Aguarde o carregamento do perfil.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        Intent intent = new Intent(
                requireContext(),
                PerfilPublicoActivity.class
        );

        intent.putExtra(
                PerfilPublicoActivity.EXTRA_ID_ARTISTA,
                idUsuario
        );

        intent.putExtra(
                PerfilPublicoActivity.EXTRA_NOME_ARTISTA,
                perfilAtual.nomeCompleto
        );

        intent.putExtra(
                PerfilPublicoActivity.EXTRA_NOME_ATELIE,
                perfilAtual.nomeAtelie
        );

        intent.putExtra(
                PerfilPublicoActivity.EXTRA_ESPECIALIDADE,
                perfilAtual.especialidade
        );

        intent.putExtra(
                PerfilPublicoActivity.EXTRA_CIDADE,
                perfilAtual.cidade
        );

        intent.putExtra(
                PerfilPublicoActivity.EXTRA_ESTADO,
                perfilAtual.estado
        );

        startActivity(intent);
    }
}