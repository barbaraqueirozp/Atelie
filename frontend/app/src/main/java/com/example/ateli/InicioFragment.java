package com.example.ateli;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.ateli.databinding.FragmentInicioBinding;

import java.util.ArrayList;
import java.util.List;
import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Handler;
import android.os.Looper;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.CurrentLocationRequest;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import androidx.appcompat.app.AlertDialog;
import org.json.JSONArray;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.ateli.api.AteliePublicoResponse;

import java.text.Normalizer;
import java.util.Collections;

import android.app.ProgressDialog;
import android.widget.EditText;
import android.text.Editable;
import android.text.TextWatcher;

import com.google.android.material.button.MaterialButton;

public class InicioFragment extends Fragment {

    private FragmentInicioBinding binding;
    private int versaoNotificacoes;
    private String categoriaSelecionada = ObraRepositorio.CATEGORIA_TODAS;
    private static final String ESTADO_CATEGORIA = "estado_categoria";
    private static final String PREFS_LOCALIZACAO = "localizacao_atelie";
    private static final String CHAVE_CIDADE = "cidade_selecionada";

    private FusedLocationProviderClient fusedLocationClient;
    private CancellationTokenSource tokenLocalizacao;

    private final Handler handlerLocalizacao =
            new Handler(Looper.getMainLooper());

    private Runnable timeoutLocalizacao;
    private int versaoConsultaCidade = 0;

    private final List<String> cidadesIBGE = new ArrayList<>();

    private static final String PREFS_CACHE_IBGE = "cache_ibge";

    private static final String CHAVE_CACHE_CIDADES = "lista_cidades";

    private static final String CHAVE_DATA_CACHE = "data_cache";

    private static final long VALIDADE_CACHE =
            30L * 24 * 60 * 60 * 1000;

    private AtelieAdapter atelieAdapter;

    private int versaoBuscaArtistas = 0;
    private ProgressDialog progressoCidades;
    private AlertDialog seletorCidade;
    private final ActivityResultLauncher<String[]> pedirLocalizacao =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    permissoes -> {

                        boolean precisa = Boolean.TRUE.equals(
                                permissoes.get(Manifest.permission.ACCESS_FINE_LOCATION)
                        );

                        boolean aproximada = Boolean.TRUE.equals(
                                permissoes.get(Manifest.permission.ACCESS_COARSE_LOCATION)
                        );

                        if (precisa || aproximada) {
                            obterLocalizacaoAtual();
                        } else if (isAdded()) {
                            Toast.makeText(
                                    requireContext(),
                                    "Permissão de localização não concedida",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }
            );

    public InicioFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        binding = FragmentInicioBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);
        android.graphics.drawable.GradientDrawable fundoBadge =
                new android.graphics.drawable.GradientDrawable();
        fundoBadge.setColor(android.graphics.Color.parseColor("#956344"));
        fundoBadge.setCornerRadius(20 * getResources().getDisplayMetrics().density);
        binding.txtBadgeNotificacoes.setBackground(fundoBadge);
        binding.btnNotificacoes.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificacoesActivity.class)));
        binding.btnModoEscuro.setOnClickListener(v -> {

            android.content.SharedPreferences prefs = requireContext()

                    .getSharedPreferences("ConfiguracoesApp", android.content.Context.MODE_PRIVATE);

            int modoAtual = androidx.appcompat.app.AppCompatDelegate.getDefaultNightMode();

            boolean ativarEscuro = (modoAtual != androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES);

            prefs.edit().putBoolean("modo_escuro", ativarEscuro).apply();

            if (ativarEscuro) {

                androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(

                        androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES);

            } else {

                androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(

                        androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);

            }
            requireActivity().recreate();
        });

        fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(requireActivity());

        restaurarTextoLocalizacao();
        binding.btnLocalizacao.setOnClickListener(v -> abrirMenuLocalizacao());

        if (savedInstanceState != null) {
            categoriaSelecionada = savedInstanceState.getString(
                    ESTADO_CATEGORIA,
                    ObraRepositorio.CATEGORIA_TODAS
            );
            atualizarDicaBusca();
        }

        mostrarSaudacao();
        configurarArtistas();
        binding.btnOutraLocalizacao.setOnClickListener(
                v -> abrirSeletorCidade()
        );

        binding.btnExplorarBrasil.setOnClickListener(v ->
                ((MainActivity) requireActivity()).abrirExplorar(ObraRepositorio.CATEGORIA_TODAS, null, true));
        binding.btnFiltros.setOnClickListener(v -> abrirMenuFiltros());
        binding.btnExplorar.setOnClickListener(v ->
                abrirExplorar(categoriaSelecionada));

        binding.btnVerTudo.setOnClickListener(v ->
                abrirExplorar(ObraRepositorio.CATEGORIA_TODAS));

        // Botão reservado para a futura implementação do modo escuro.


        binding.tilBusca.setEndIconOnClickListener(v -> {
            String termoBuscar = binding.campoBusca.getText().toString().trim();

            if (termoBuscar.isEmpty()) {
                binding.campoBusca.requestFocus();
            } else {
                abrirExplorar(ObraRepositorio.CATEGORIA_TODAS, termoBuscar);
            }
        });
    }
    private void abrirMenuFiltros() {
        PopupMenu menu = new PopupMenu(requireContext(), binding.btnFiltros);

        menu.getMenu().add(ObraRepositorio.CATEGORIA_TODAS);
        menu.getMenu().add(ObraRepositorio.PINTURA);
        menu.getMenu().add(ObraRepositorio.ESCULTURA);
        menu.getMenu().add(ObraRepositorio.FOTOGRAFIA);

        menu.setOnMenuItemClickListener(item -> {
            categoriaSelecionada = String.valueOf(item.getTitle());
            atualizarDicaBusca();
            return true;
        });

        menu.show();
    }

    private void atualizarDicaBusca() {
        if (ObraRepositorio.CATEGORIA_TODAS.equals(categoriaSelecionada)) {
            binding.tilBusca.setHint("Pesquisar artista ou obra");
        } else {
            binding.tilBusca.setHint("Pesquisar em: " + categoriaSelecionada);
        }
    }

    private void mostrarSaudacao() {
        String nome = requireActivity().getIntent()
                .getStringExtra(MainActivity.EXTRA_NOME_USUARIO);

        if (nome == null || nome.trim().isEmpty()) {
            binding.txtSaudacao.setText("Olá!");
        } else {
            String primeiroNome = nome.trim().split("\\s+")[0];
            binding.txtSaudacao.setText("Olá, " + primeiroNome + "!");
        }
    }
    private void configurarDestaques() {

        binding.cardSemObras.setVisibility(View.GONE);
        binding.rvDestaques.setVisibility(View.GONE);
        binding.btnVerTudo.setVisibility(View.GONE);

        ObraAdapter adapter = new ObraAdapter(
                new ArrayList<>(), true, this::abrirDetalhe
        );

        binding.rvDestaques.setAdapter(adapter);
        binding.rvDestaques.setHasFixedSize(true);

        ObraRepositorio.listarTodas(new ObraRepositorio.Resultado<List<Obra>>() {

            @Override
            public void sucesso(List<Obra> obras) {

                if (!isAdded() || binding == null) return;

                if (binding.rvDestaques.getAdapter() != adapter) return;

                List<Obra> obrasFiltradas =
                        filtrarObrasPorLocalizacao(obras);

                adapter.atualizarLista(obrasFiltradas);

                boolean semObras = obrasFiltradas.isEmpty();

                binding.cardSemObras.setVisibility(
                        semObras ? View.VISIBLE : View.GONE
                );

                binding.rvDestaques.setVisibility(
                        semObras ? View.GONE : View.VISIBLE
                );

                binding.btnVerTudo.setVisibility(
                        semObras ? View.GONE : View.VISIBLE
                );
            }

            @Override
            public void erro(String mensagem) {

                if (!isAdded() || binding == null) return;

                if (binding.rvDestaques.getAdapter() != adapter) return;

                Toast.makeText(
                        requireContext(),
                        mensagem,
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private String normalizarTexto(String texto) {

        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    private List<Obra> filtrarObrasPorLocalizacao(List<Obra> obras) {

        String localizacao = requireContext()
                .getSharedPreferences(
                        PREFS_LOCALIZACAO,
                        Context.MODE_PRIVATE
                ).getString(CHAVE_CIDADE, null);

        if (localizacao == null || localizacao.isEmpty()) {
            return obras;
        }

        List<Obra> obrasFiltradas = new ArrayList<>();

        for (Obra obra : obras) {

            if (obra.getCidade() == null || obra.getEstado() == null) {
                continue;
            }

            String localizacaoObra =
                    obra.getCidade() + ", " + obra.getEstado();

            if (normalizarTexto(localizacaoObra)
                    .equals(normalizarTexto(localizacao))) {

                obrasFiltradas.add(obra);
            }
        }

        return obrasFiltradas;
    }
    private void abrirDetalhe(Obra obra) {
        Intent intent = new Intent(requireContext(), ObraDetalheActivity.class);
        intent.putExtra(ObraDetalheActivity.EXTRA_OBRA_ID, obra.getId());
        startActivity(intent);
    }
    private void abrirExplorar(String categoria) {
        abrirExplorar(categoria, null);
    }

    private void abrirExplorar(String categoria, String busca) {
        ((MainActivity) requireActivity()).abrirExplorar(categoria, busca, false);
    }
    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(ESTADO_CATEGORIA, categoriaSelecionada);
    }
    private void abrirMenuLocalizacao() {
        PopupMenu menu = new PopupMenu(requireContext(), binding.btnLocalizacao);

        menu.getMenu().add("Usar localização atual");
        menu.getMenu().add("Escolher outra localização");

        menu.setOnMenuItemClickListener(item -> {

            if ("Usar localização atual".contentEquals(item.getTitle())) {

                boolean precisa = ContextCompat.checkSelfPermission(
                        requireContext(), Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

                boolean aproximada = ContextCompat.checkSelfPermission(
                        requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

                if (precisa || aproximada) {
                    obterLocalizacaoAtual();
                } else {
                    pedirLocalizacao.launch(new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    });
                }

            } else {
                abrirSeletorCidade();
            }

            return true;
        });

        menu.show();
    }

    private void obterLocalizacaoAtual() {
        if (!isAdded() || binding == null) return;
        versaoConsultaCidade++;
        boolean precisa = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean aproximada = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (!precisa && !aproximada) {
            pedirLocalizacao.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
            return;
        }

        LocationManager gerenciador = (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);
        if (gerenciador == null || !gerenciador.isLocationEnabled()) {
            restaurarTextoLocalizacao();
            Toast.makeText(requireContext(), "Ative a localização do dispositivo", Toast.LENGTH_LONG).show();
            return;
        }

        if (tokenLocalizacao != null) tokenLocalizacao.cancel();
        if (timeoutLocalizacao != null) handlerLocalizacao.removeCallbacks(timeoutLocalizacao);
        tokenLocalizacao = new CancellationTokenSource();
        CancellationTokenSource pedidoAtual = tokenLocalizacao;
        binding.btnLocalizacao.setText("Obtendo localização...");

        // Solicita uma nova localização ao invés de reutilizar a anterior.
        solicitarLocalizacaoAtual(pedidoAtual, precisa);
    }

    private void solicitarLocalizacaoAtual(CancellationTokenSource pedido, boolean precisa) {
        if (tokenLocalizacao != pedido) return;

        CurrentLocationRequest requisicao = new CurrentLocationRequest.Builder()
                .setPriority(precisa
                        ? Priority.PRIORITY_HIGH_ACCURACY
                        : Priority.PRIORITY_BALANCED_POWER_ACCURACY)
                .setMaxUpdateAgeMillis(0)
                .setDurationMillis(15_000)
                .build();

        timeoutLocalizacao = () -> {
            if (tokenLocalizacao == pedido) {
                finalizarErroLocalizacao(
                        pedido,
                        "Tempo esgotado ao obter localização"
                );
            }
        };

        handlerLocalizacao.postDelayed(timeoutLocalizacao, 16_000);

        try {
            fusedLocationClient.getCurrentLocation(requisicao, pedido.getToken())
                    .addOnSuccessListener(local -> {
                        if (tokenLocalizacao != pedido) return;

                        if (local == null) {
                            finalizarErroLocalizacao(
                                    pedido,
                                    "Não foi possível obter uma nova localização"
                            );
                        } else {
                            concluirLocalizacao(pedido, local);
                        }
                    })
                    .addOnFailureListener(erro -> {
                        if (tokenLocalizacao == pedido) {
                            finalizarErroLocalizacao(
                                    pedido,
                                    "Erro ao obter localização: " + erro.getMessage()
                            );
                        }
                    });

        } catch (SecurityException e) {
            finalizarErroLocalizacao(
                    pedido,
                    "Permissão de localização insuficiente"
            );
        }
    }

    private void concluirLocalizacao(CancellationTokenSource pedido, Location local) {
        if (tokenLocalizacao != pedido || !isAdded() || binding == null) return;
        if (timeoutLocalizacao != null) handlerLocalizacao.removeCallbacks(timeoutLocalizacao);
        tokenLocalizacao = null;
        binding.btnLocalizacao.setText("Identificando cidade...");
        mostrarCidade(local.getLatitude(), local.getLongitude());
    }

    private void finalizarErroLocalizacao(CancellationTokenSource pedido, String mensagem) {
        if (tokenLocalizacao != pedido || !isAdded() || binding == null) return;
        if (timeoutLocalizacao != null) handlerLocalizacao.removeCallbacks(timeoutLocalizacao);
        pedido.cancel();
        tokenLocalizacao = null;
        restaurarTextoLocalizacao();
        Toast.makeText(requireContext(), mensagem, Toast.LENGTH_LONG).show();
    }

    private void mostrarCidade(double latitude, double longitude) {
        final int versaoConsulta = ++versaoConsultaCidade;

        binding.btnLocalizacao.setText("Identificando cidade...");

        new Thread(() -> {
            String resultado = null;
            String erro = null;
            HttpURLConnection conexao = null;

            try {
                String endereco = "http://10.0.2.2:8080/localizacao/cidade"
                        + "?latitude=" + latitude
                        + "&longitude=" + longitude;

                URL url = new URL(endereco);
                conexao = (HttpURLConnection) url.openConnection();

                conexao.setRequestMethod("GET");
                conexao.setConnectTimeout(5000);
                conexao.setReadTimeout(10000);
                conexao.setRequestProperty("Accept", "application/json");

                int status = conexao.getResponseCode();

                if (status != HttpURLConnection.HTTP_OK) {
                    throw new Exception("API retornou HTTP " + status);
                }

                StringBuilder resposta = new StringBuilder();

                try (BufferedReader leitor = new BufferedReader(
                        new InputStreamReader(
                                conexao.getInputStream(),
                                StandardCharsets.UTF_8
                        ))) {

                    String linha;

                    while ((linha = leitor.readLine()) != null) {
                        resposta.append(linha);
                    }
                }

                JSONObject json = new JSONObject(resposta.toString());

                String cidade = json.optString("cidade", "");
                String uf = json.optString("uf", "");

                if (!cidade.isEmpty()) {
                    resultado = cidade;

                    if (!uf.isEmpty()) {
                        resultado += ", " + uf;
                    }
                } else {
                    erro = "A API não retornou uma cidade";
                }

            } catch (Exception e) {
                android.util.Log.e(
                        "AtelieLocalizacao",
                        "Erro ao consultar API de localização",
                        e
                );

                erro = "Não foi possível consultar a API de localização";

            } finally {
                if (conexao != null) {
                    conexao.disconnect();
                }
            }

            final String cidadeEncontrada = resultado;
            final String mensagemErro = erro;

            handlerLocalizacao.post(() -> {
                if (!isAdded() || binding == null
                        || versaoConsulta != versaoConsultaCidade) return;

                if (cidadeEncontrada != null) {
                    atualizarBotaoLocalizacao(cidadeEncontrada);
                } else {
                    restaurarTextoLocalizacao();

                    Toast.makeText(
                            requireContext(),
                            mensagemErro != null
                                    ? mensagemErro
                                    : "Não foi possível identificar a cidade",
                            Toast.LENGTH_LONG
                    ).show();
                }
            });
        }).start();
    }

    private void atualizarBotaoLocalizacao(String cidade) {

        binding.btnLocalizacao.setText("⌖  " + cidade + "  ▾");

        requireContext().getSharedPreferences(PREFS_LOCALIZACAO, Context.MODE_PRIVATE)
                .edit()
                .putString(CHAVE_CIDADE, cidade)
                .apply();

        configurarDestaques();
        carregarArtistas();
    }

    private void restaurarTextoLocalizacao() {
        String cidade = requireContext().getSharedPreferences(PREFS_LOCALIZACAO, Context.MODE_PRIVATE)
                .getString(CHAVE_CIDADE, null);
        binding.btnLocalizacao.setText(cidade == null || cidade.isEmpty()
                ? "⌖  Artistas próximos  ▾" : "⌖  " + cidade + "  ▾");
    }
    private void salvarCacheCidades(List<String> cidades) {

        JSONArray json = new JSONArray();

        for (String cidade : cidades) {
            json.put(cidade);
        }

        requireContext().getSharedPreferences(PREFS_CACHE_IBGE, Context.MODE_PRIVATE)
                .edit()
                .putString(CHAVE_CACHE_CIDADES, json.toString())
                .putLong(CHAVE_DATA_CACHE, System.currentTimeMillis())
                .apply();
    }
    private boolean recuperarCacheCidades() {

        android.content.SharedPreferences prefs =
                requireContext().getSharedPreferences(PREFS_CACHE_IBGE, Context.MODE_PRIVATE);

        String json = prefs.getString(CHAVE_CACHE_CIDADES, null);

        long dataCache = prefs.getLong(CHAVE_DATA_CACHE, 0);

        if (json == null) {
            return false;
        }

        if (System.currentTimeMillis() - dataCache > VALIDADE_CACHE) {
            return false;
        }

        try {

            JSONArray array = new JSONArray(json);

            List<String> cidades = new ArrayList<>();

            for (int i = 0; i < array.length(); i++) {
                cidades.add(array.getString(i));
            }

            if (cidades.isEmpty()) {
                return false;
            }

            cidadesIBGE.clear();
            cidadesIBGE.addAll(cidades);

            return true;

        } catch (Exception e) {

            android.util.Log.e(
                    "AtelieIBGE",
                    "Erro ao recuperar cache",
                    e
            );

            return false;
        }
    }

    private void carregarCidadesIBGE() {

        if (recuperarCacheCidades()) {
            abrirSeletorCidade();
            return;
        }

        if (progressoCidades != null) return;
        ProgressDialog progresso = new ProgressDialog(requireContext());
        progressoCidades = progresso;
        progresso.setMessage("Carregando cidades...");
        progresso.setCancelable(false);
        progresso.show();

        new Thread(() -> {

            HttpURLConnection conexao = null;
            List<String> cidades = new ArrayList<>();

            try {

                URL url = new URL(
                        "https://servicodados.ibge.gov.br/api/v1/localidades/municipios"
                );

                conexao = (HttpURLConnection) url.openConnection();

                conexao.setRequestMethod("GET");
                conexao.setConnectTimeout(10000);
                conexao.setReadTimeout(20000);

                if (conexao.getResponseCode() != 200) {
                    throw new Exception("Erro na API do IBGE");
                }

                StringBuilder resposta = new StringBuilder();

                try (BufferedReader leitor = new BufferedReader(
                        new InputStreamReader(
                                conexao.getInputStream(),
                                StandardCharsets.UTF_8
                        ))) {

                    String linha;

                    while ((linha = leitor.readLine()) != null) {
                        resposta.append(linha);
                    }
                }

                JSONArray municipios = new JSONArray(resposta.toString());

                for (int i = 0; i < municipios.length(); i++) {

                    JSONObject municipio = municipios.getJSONObject(i);

                    String nome = municipio.getString("nome");

                    String uf = "";

                    JSONObject microrregiao =
                            municipio.optJSONObject("microrregiao");

                    if (microrregiao != null) {

                        JSONObject mesorregiao =
                                microrregiao.optJSONObject("mesorregiao");

                        if (mesorregiao != null) {

                            JSONObject estado =
                                    mesorregiao.optJSONObject("UF");

                            if (estado != null) {
                                uf = estado.optString("sigla", "");
                            }
                        }
                    }

                    if (uf.isEmpty()) {

                        JSONObject regiaoImediata =
                                municipio.optJSONObject("regiao-imediata");

                        if (regiaoImediata != null) {

                            JSONObject regiaoIntermediaria =
                                    regiaoImediata.optJSONObject("regiao-intermediaria");

                            if (regiaoIntermediaria != null) {

                                JSONObject estado =
                                        regiaoIntermediaria.optJSONObject("UF");

                                if (estado != null) {
                                    uf = estado.optString("sigla", "");
                                }
                            }
                        }
                    }

                    if (uf.isEmpty()) {
                        continue;
                    }

                    cidades.add(nome + ", " + uf);
                }

                Collections.sort(cidades);


                handlerLocalizacao.post(() -> {

                    if (!isAdded() || binding == null || progressoCidades != progresso) return;

                    progresso.dismiss();
                    progressoCidades = null;

                    salvarCacheCidades(cidades);
                    cidadesIBGE.clear();
                    cidadesIBGE.addAll(cidades);

                    abrirSeletorCidade();
                });

            } catch (Exception e) {

                android.util.Log.e(
                        "AtelieIBGE",
                        "Erro ao carregar municípios",
                        e
                );

                handlerLocalizacao.post(() -> {

                    if (!isAdded() || binding == null || progressoCidades != progresso) return;

                    progresso.dismiss();
                    progressoCidades = null;

                    Toast.makeText(
                            requireContext(),
                            "Não foi possível carregar as cidades",
                            Toast.LENGTH_LONG
                    ).show();
                });

            } finally {

                if (conexao != null) {
                    conexao.disconnect();
                }
            }

        }).start();
    }

    private List<String> filtrarCidades(String texto) {

        String busca = normalizarTexto(texto);

        List<String> exatas = new ArrayList<>();
        List<String> comecamCom = new ArrayList<>();
        List<String> contem = new ArrayList<>();

        for (String cidade : cidadesIBGE) {

            String nome = normalizarTexto(
                    cidade.split(", ", 2)[0]
            );

            String cidadeCompleta = normalizarTexto(cidade);

            if (nome.equals(busca)
                    || cidadeCompleta.equals(busca)) {

                exatas.add(cidade);

            } else if (nome.startsWith(busca)) {

                comecamCom.add(cidade);

            } else if (cidadeCompleta.contains(busca)) {

                contem.add(cidade);
            }
        }

        List<String> resultado = new ArrayList<>();

        resultado.addAll(exatas);
        resultado.addAll(comecamCom);
        resultado.addAll(contem);

        return resultado;
    }
    private void abrirSeletorCidade() {
        if (!isAdded() || binding == null || seletorCidade != null) return;

        if (cidadesIBGE.isEmpty()) {
            carregarCidadesIBGE();
            return;
        }

        View view = getLayoutInflater().inflate(
                R.layout.dialog_localizacao, null
        );

        EditText campoPesquisa = view.findViewById(
                R.id.campoPesquisaCidade
        );

        RecyclerView rvCidades = view.findViewById(
                R.id.rvCidades
        );

        MaterialButton btnCancelar = view.findViewById(
                R.id.btnCancelarLocalizacao
        );

        MaterialButton btnConfirmar = view.findViewById(
                R.id.btnConfirmarLocalizacao
        );

        String cidadeAtual = requireContext().getSharedPreferences(
                PREFS_LOCALIZACAO, Context.MODE_PRIVATE
        ).getString(CHAVE_CIDADE, null);

        CidadeAdapter adapter = new CidadeAdapter(cidadeAtual);

        rvCidades.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        rvCidades.setAdapter(adapter);

        adapter.atualizarLista(cidadesIBGE);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(view)
                .create();

        campoPesquisa.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start,
                    int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start,
                    int before, int count) {

                adapter.atualizarLista(
                        filtrarCidades(s.toString())
                );

                rvCidades.scrollToPosition(0);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        btnCancelar.setOnClickListener(v -> dialog.dismiss());

        btnConfirmar.setOnClickListener(v -> {

            String cidade = adapter.getCidadeSelecionada();

            if (cidade == null || !cidadesIBGE.contains(cidade)) {

                Toast.makeText(
                        requireContext(),
                        "Selecione uma cidade",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            if (tokenLocalizacao != null) {
                tokenLocalizacao.cancel();
                tokenLocalizacao = null;
            }

            if (timeoutLocalizacao != null) {
                handlerLocalizacao.removeCallbacks(
                        timeoutLocalizacao
                );
            }

            versaoConsultaCidade++;

            atualizarBotaoLocalizacao(cidade);

            dialog.dismiss();
        });

        seletorCidade = dialog;
        dialog.setOnDismissListener(d -> { if (seletorCidade == dialog) seletorCidade = null; });
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(
                    android.R.color.transparent
            );
        }
    }
    private void configurarArtistas() {

        atelieAdapter = new AtelieAdapter(atelie -> {

            Intent intent = new Intent(
                    requireContext(),
                    PerfilPublicoActivity.class
            );

            intent.putExtra(
                    PerfilPublicoActivity.EXTRA_ID_ARTISTA,
                    atelie.getIdUsuario().intValue()
            );

            intent.putExtra(
                    PerfilPublicoActivity.EXTRA_NOME_ARTISTA,
                    atelie.getNomeArtista()
            );

            intent.putExtra(
                    PerfilPublicoActivity.EXTRA_NOME_ATELIE,
                    atelie.getNomeAtelie()
            );

            intent.putExtra(
                    PerfilPublicoActivity.EXTRA_ESPECIALIDADE,
                    atelie.getEspecialidade()
            );

            intent.putExtra(
                    PerfilPublicoActivity.EXTRA_CIDADE,
                    atelie.getCidade()
            );

            intent.putExtra(
                    PerfilPublicoActivity.EXTRA_ESTADO,
                    atelie.getEstado()
            );

            intent.putExtra(
                    PerfilPublicoActivity.EXTRA_ACEITA_VISITAS,
                    atelie.isAceitaVisitas()
            );

            startActivity(intent);

        });

        binding.rvArtistas.setLayoutManager(
                new LinearLayoutManager(
                        requireContext(),
                        LinearLayoutManager.HORIZONTAL,
                        false
                )
        );

        binding.rvArtistas.setAdapter(atelieAdapter);

        carregarArtistas();
    }
    private void carregarArtistas() {

        if (atelieAdapter == null) {
            return;
        }

        final int versao = ++versaoBuscaArtistas;

        String localizacao = requireContext().getSharedPreferences(
                PREFS_LOCALIZACAO,
                Context.MODE_PRIVATE
        ).getString(CHAVE_CIDADE, null);

        atelieAdapter.atualizarLista(null);

        binding.rvArtistas.setVisibility(View.GONE);
        binding.txtSemArtistas.setVisibility(View.VISIBLE);

        if (localizacao == null || localizacao.trim().isEmpty()) {

            binding.txtSubtituloArtistas.setText(
                    "Descubra artistas da sua região."
            );

            binding.txtSemArtistas.setText(
                    "Selecione uma localização para encontrar artistas."
            );

            return;
        }

        String[] partes = localizacao.split(", ", 2);

        String cidade = partes[0].trim();

        String estado = partes.length > 1
                ? partes[1].trim()
                : null;

        binding.txtSubtituloArtistas.setText(
                "Conheça os artistas de " + localizacao + "."
        );

        binding.txtSemArtistas.setText("Carregando artistas...");

        AtelieRepositorio.listarPorLocalizacao(
                cidade,
                estado,
                new AtelieRepositorio.Resultado<List<AteliePublicoResponse>>() {

                    @Override
                    public void sucesso(List<AteliePublicoResponse> atelies) {

                        if (!isAdded() || binding == null
                                || versao != versaoBuscaArtistas) {
                            return;
                        }

                        atelieAdapter.atualizarLista(atelies);

                        boolean vazio = atelies.isEmpty();

                        binding.rvArtistas.setVisibility(
                                vazio ? View.GONE : View.VISIBLE
                        );

                        binding.txtSemArtistas.setVisibility(
                                vazio ? View.VISIBLE : View.GONE
                        );

                        binding.txtSemArtistas.setText(
                                "Ainda não encontramos artistas em "
                                        + localizacao + "."
                        );
                    }

                    @Override
                    public void erro(String mensagem) {

                        if (!isAdded() || binding == null
                                || versao != versaoBuscaArtistas) {
                            return;
                        }

                        binding.rvArtistas.setVisibility(View.GONE);

                        binding.txtSemArtistas.setVisibility(View.VISIBLE);

                        binding.txtSemArtistas.setText(
                                "Não foi possível carregar os artistas."
                        );
                    }
                }
        );
    }
    @Override
    public void onDestroyView() {
        versaoNotificacoes++;
        versaoConsultaCidade++;
        versaoBuscaArtistas++;
        if (tokenLocalizacao != null) {
            tokenLocalizacao.cancel();
            tokenLocalizacao = null;
        }
        if (timeoutLocalizacao != null) {
            handlerLocalizacao.removeCallbacks(timeoutLocalizacao);
            timeoutLocalizacao = null;
        }
        if (progressoCidades != null) {
            progressoCidades.dismiss();
            progressoCidades = null;
        }
        if (seletorCidade != null) {
            seletorCidade.dismiss();
            seletorCidade = null;
        }
        atelieAdapter = null;
        binding = null;
        super.onDestroyView();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding == null || !isAdded()) return;

        // Reconsulta as obras disponíveis ao retornar à tela inicial.
        configurarDestaques();
        atualizarContadorNotificacoes();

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

    private void atualizarContadorNotificacoes() {
        if (!isAdded() || binding == null) return;
        final int versao = ++versaoNotificacoes;
        final String token = Sessao.token(requireContext());
        binding.txtBadgeNotificacoes.setVisibility(View.GONE);
        binding.btnNotificacoes.setContentDescription("Notificações");
        if (token == null || token.trim().isEmpty()) return;

        NotificacaoRepositorio.contarNaoLidas(
                new NotificacaoRepositorio.Resultado<com.example.ateli.api.NotificacaoContadorResponse>() {
                    @Override
                    public void sucesso(com.example.ateli.api.NotificacaoContadorResponse dados) {
                        if (!isAdded() || binding == null || versao != versaoNotificacoes
                                || !token.equals(Sessao.token(requireContext()))) return;
                        long total = dados.getTotal();
                        binding.txtBadgeNotificacoes.setText(total > 99 ? "99+" : String.valueOf(total));
                        binding.txtBadgeNotificacoes.setVisibility(total > 0 ? View.VISIBLE : View.GONE);
                        binding.btnNotificacoes.setContentDescription("Notificações: " + total + " não lidas");
                    }

                    @Override
                    public void erro(String mensagem) {
                        if (!isAdded() || binding == null || versao != versaoNotificacoes
                                || !token.equals(Sessao.token(requireContext()))) return;
                        binding.txtBadgeNotificacoes.setVisibility(View.GONE);
                        binding.btnNotificacoes.setContentDescription("Notificações: contador indisponível");
                    }
                });
    }

    private void atualizarCoracoes() {
        if (binding == null || !isAdded()) return;
        RecyclerView.Adapter<?> atual = binding.rvDestaques.getAdapter();
        if (atual != null) atual.notifyDataSetChanged();
    }
}
