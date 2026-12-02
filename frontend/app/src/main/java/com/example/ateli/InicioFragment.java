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
import android.location.Geocoder;
import android.location.Address;
import java.util.Locale;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import androidx.appcompat.app.AlertDialog;
import org.json.JSONArray;
import java.util.concurrent.Executors;

public class InicioFragment extends Fragment {

    private FragmentInicioBinding binding;
    private String categoriaSelecionada = ObraRepositorio.CATEGORIA_TODAS;
    private static final String ESTADO_CATEGORIA = "estado_categoria";
    private static final String PREFS_LOCALIZACAO = "localizacao_atelie";
    private static final String CHAVE_CIDADE = "cidade_selecionada";

    private FusedLocationProviderClient fusedLocationClient;
    private CancellationTokenSource tokenLocalizacao;

    private final Handler handlerLocalizacao =
            new Handler(Looper.getMainLooper());

    private Runnable timeoutLocalizacao;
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
        configurarDestaques();
        binding.btnFiltros.setOnClickListener(v -> abrirMenuFiltros());
        binding.btnExplorar.setOnClickListener(v ->
                abrirExplorar(categoriaSelecionada));

        binding.btnVerTudo.setOnClickListener(v ->
                abrirExplorar(ObraRepositorio.CATEGORIA_TODAS));

        binding.btnArte.setOnClickListener(v ->
                abrirExplorar(ObraRepositorio.CATEGORIA_TODAS));

        binding.btnBusca.setOnClickListener(v -> {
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
        ObraAdapter adapter = new ObraAdapter(
                new ArrayList<>(),
                true,
                this::abrirDetalhe
        );

        binding.rvDestaques.setAdapter(adapter);
        binding.rvDestaques.setHasFixedSize(true);

        ObraRepositorio.listarTodas(new ObraRepositorio.Resultado<List<Obra>>() {
            @Override
            public void sucesso(List<Obra> obras) {
                if (!isAdded() || binding == null) return;
                adapter.atualizarLista(obras);
            }

            @Override
            public void erro(String mensagem) {
                if (!isAdded() || binding == null) return;
                Toast.makeText(requireContext(), mensagem, Toast.LENGTH_LONG).show();
            }
        });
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
        Intent intent = new Intent(requireContext(), ExplorarActivity.class);

        intent.putExtra(ExplorarActivity.EXTRA_CATEGORIA, categoria);

        if (busca != null && !busca.isEmpty()) {
            intent.putExtra("EXTRA_BUSCA", busca);
        }

        startActivity(intent);
    }
    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(ESTADO_CATEGORIA, categoriaSelecionada);
    }
    private void restaurarTextoLocalizacao() {
        String cidade = requireContext()
                .getSharedPreferences(PREFS_LOCALIZACAO, android.content.Context.MODE_PRIVATE)
                .getString(CHAVE_CIDADE, null);

        binding.btnLocalizacao.setText(
                cidade == null || cidade.isEmpty()
                        ? "⌖  Artistas próximos  ▾"
                        : "⌖  " + cidade + "  ▾"
        );
    }
    private void abrirMenuLocalizacao() {
        PopupMenu menu = new PopupMenu(requireContext(), binding.btnLocalizacao);

        menu.getMenu().add("Usar localização atual");
        menu.getMenu().add("Escolher outra localização");

        menu.setOnMenuItemClickListener(item -> {
            if ("Usar localização atual".contentEquals(item.getTitle())) {

                boolean precisa = ContextCompat.checkSelfPermission(
                        requireContext(),
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

                boolean aproximada = ContextCompat.checkSelfPermission(
                        requireContext(),
                        Manifest.permission.ACCESS_COARSE_LOCATION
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
        boolean precisa = ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        boolean aproximada = ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        if (!precisa && !aproximada) {
            pedirLocalizacao.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
            return;
        }

        LocationManager gerenciador = (LocationManager)
                requireContext().getSystemService(Context.LOCATION_SERVICE);

        if (gerenciador == null || !gerenciador.isLocationEnabled()) {
            restaurarTextoLocalizacao();
            Toast.makeText(
                    requireContext(),
                    "Ative a localização do dispositivo",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        if (tokenLocalizacao != null) tokenLocalizacao.cancel();

        if (timeoutLocalizacao != null) {
            handlerLocalizacao.removeCallbacks(timeoutLocalizacao);
        }

        tokenLocalizacao = new CancellationTokenSource();
        CancellationTokenSource pedidoAtual = tokenLocalizacao;

        binding.btnLocalizacao.setText("Obtendo localização...");

        solicitarLocalizacaoAtual(pedidoAtual, precisa);
    }

    private void solicitarLocalizacaoAtual(
            CancellationTokenSource pedidoAtual,
            boolean precisa) {

        CurrentLocationRequest requisicao =
                new CurrentLocationRequest.Builder()
                        .setPriority(precisa
                                ? Priority.PRIORITY_HIGH_ACCURACY
                                : Priority.PRIORITY_BALANCED_POWER_ACCURACY)
                        .setMaxUpdateAgeMillis(0)
                        .build();

        try {
            fusedLocationClient.getCurrentLocation(
                    requisicao,
                    pedidoAtual.getToken()
            ).addOnSuccessListener(localizacao -> {
                if (!isAdded() || binding == null ||
                        pedidoAtual != tokenLocalizacao) return;

                if (localizacao != null) {
                    salvarCidadeDaLocalizacao(localizacao);

                    Toast.makeText(
                            requireContext(),
                            "Localização obtida com sucesso!",
                            Toast.LENGTH_SHORT
                    ).show();

                } else {
                    restaurarTextoLocalizacao();

                    Toast.makeText(
                            requireContext(),
                            "Não foi possível obter a localização",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            }).addOnFailureListener(erro -> {
                if (!isAdded() || binding == null ||
                        pedidoAtual != tokenLocalizacao) return;

                restaurarTextoLocalizacao();

                Toast.makeText(
                        requireContext(),
                        "Erro ao obter localização: " + erro.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            });

        } catch (SecurityException erro) {
            if (!isAdded() || binding == null) return;

            restaurarTextoLocalizacao();
            Toast.makeText(
                    requireContext(),
                    "Permissão de localização necessária",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }
    private void salvarCidadeDaLocalizacao(Location localizacao) {
        Geocoder geocoder = new Geocoder(
                requireContext(),
                new Locale("pt", "BR")
        );

        if (android.os.Build.VERSION.SDK_INT >= 33) {
            geocoder.getFromLocation(
                    localizacao.getLatitude(),
                    localizacao.getLongitude(),
                    1,
                    enderecos -> {
                        if (!isAdded() || binding == null) return;

                        requireActivity().runOnUiThread(() -> {
                            if (!isAdded() || binding == null) return;

                            if (enderecos != null && !enderecos.isEmpty()) {
                                String cidade = enderecos.get(0).getLocality();

                                if (cidade != null && !cidade.isEmpty()) {
                                    requireContext()
                                            .getSharedPreferences(
                                                    PREFS_LOCALIZACAO,
                                                    Context.MODE_PRIVATE
                                            )
                                            .edit()
                                            .putString(CHAVE_CIDADE, cidade)
                                            .apply();

                                    restaurarTextoLocalizacao();
                                }
                            }
                        });
                    }
            );
        }
    }
    private void abrirSeletorCidade() {

        AutoCompleteTextView campoCidade =
                new AutoCompleteTextView(requireContext());

        campoCidade.setHint("Digite o nome da cidade");
        campoCidade.setThreshold(2);
        campoCidade.setSingleLine(true);

        List<String> cidades = new ArrayList<>();

        cidades.add("Goiânia - GO");
        cidades.add("Anápolis - GO");
        cidades.add("Goianésia - GO");
        cidades.add("Brasília - DF");
        cidades.add("São Paulo - SP");

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                cidades
        );

        campoCidade.setAdapter(adapter);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Escolher localização")
                .setView(campoCidade, 48, 24, 48, 24)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Confirmar", null)
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {

                    String cidade = campoCidade.getText()
                            .toString().trim();

                    if (!cidades.contains(cidade)) {
                        campoCidade.setError("Selecione uma cidade da lista");
                        return;
                    }

                    if (tokenLocalizacao != null) {
                        tokenLocalizacao.cancel();
                        tokenLocalizacao = null;
                    }

                    requireContext()
                            .getSharedPreferences(
                                    PREFS_LOCALIZACAO,
                                    Context.MODE_PRIVATE
                            )
                            .edit()
                            .putString(CHAVE_CIDADE, cidade)
                            .apply();

                    restaurarTextoLocalizacao();

                    dialog.dismiss();
                });
    }


    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }


}