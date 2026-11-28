package com.example.ateli;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.Bundle;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import com.google.android.gms.location.CurrentLocationRequest;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.ateli.databinding.ActivityMainBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    /** Chave do nome do usuário enviado pelo Login. */
    public static final String EXTRA_NOME_USUARIO = "com.example.ateli.EXTRA_NOME_USUARIO";

    private static final String ESTADO_CATEGORIA = "estado_categoria";

    private ActivityMainBinding binding;

    /** Categoria escolhida no menu de filtros (enviada para o Explorar). */
    private String categoriaSelecionada = ObraRepositorio.CATEGORIA_TODAS;

    private static final String PREFS_LOCALIZACAO = "localizacao_atelie";
    private static final String CHAVE_CIDADE = "cidade_selecionada";
    private FusedLocationProviderClient fusedLocationClient;
    private CancellationTokenSource tokenLocalizacao;
    private final Handler handlerLocalizacao = new Handler(Looper.getMainLooper());
    private Runnable timeoutLocalizacao;

    private final ActivityResultLauncher<String[]> pedirLocalizacao =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), permissoes -> {
                boolean precisa = Boolean.TRUE.equals(permissoes.get(Manifest.permission.ACCESS_FINE_LOCATION));
                boolean aproximada = Boolean.TRUE.equals(permissoes.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                if (precisa || aproximada) {
                    obterLocalizacaoAtual();
                } else {
                    Toast.makeText(this, "Permissão de localização não concedida", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        restaurarTextoLocalizacao();

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        if (savedInstanceState != null) {
            categoriaSelecionada = savedInstanceState.getString(
                    ESTADO_CATEGORIA, ObraRepositorio.CATEGORIA_TODAS);
            atualizarDicaBusca();
        }

        mostrarSaudacao();
        configurarDestaques();

        binding.btnLocalizacao.setOnClickListener(v -> abrirMenuLocalizacao());
        binding.btnFiltros.setOnClickListener(v -> abrirMenuFiltros());

        binding.btnExplorar.setOnClickListener(v -> abrirExplorar(categoriaSelecionada));
        binding.btnVerTudo.setOnClickListener(v -> abrirExplorar(ObraRepositorio.CATEGORIA_TODAS));
        binding.btnArte.setOnClickListener(v -> abrirExplorar(ObraRepositorio.CATEGORIA_TODAS));
        binding.btnBusca.setOnClickListener(v -> binding.campoBusca.requestFocus());
        binding.navExplorar.setOnClickListener(v -> abrirExplorar(ObraRepositorio.CATEGORIA_TODAS));
        binding.navPerfil.setOnClickListener(v ->
                startActivity(new Intent(this, PerfilActivity.class)));
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(ESTADO_CATEGORIA, categoriaSelecionada);
    }

    @Override
    protected void onDestroy() {
        if (tokenLocalizacao != null) tokenLocalizacao.cancel();
        if (timeoutLocalizacao != null) handlerLocalizacao.removeCallbacks(timeoutLocalizacao);
        super.onDestroy();
    }

    // =========================
    // DADOS RECEBIDOS VIA INTENT
    // =========================

    private void mostrarSaudacao() {
        String nome = getIntent().getStringExtra(EXTRA_NOME_USUARIO);
        if (nome == null || nome.trim().isEmpty()) {
            binding.txtSaudacao.setText("Olá!");
        } else {
            String primeiroNome = nome.trim().split("\\s+")[0];
            binding.txtSaudacao.setText("Olá, " + primeiroNome + "!");
        }
    }

    // =========================
    // RECYCLERVIEW DE DESTAQUES
    // =========================

    private void configurarDestaques() {
        // Começa vazio e preenche quando a API responder
        ObraAdapter adapter = new ObraAdapter(new ArrayList<>(), true, this::abrirDetalhe);
        binding.rvDestaques.setAdapter(adapter);
        binding.rvDestaques.setHasFixedSize(true);

        ObraRepositorio.listarTodas(new ObraRepositorio.Resultado<List<Obra>>() {
            @Override
            public void sucesso(List<Obra> obras) {
                if (isFinishing() || isDestroyed()) return;
                adapter.atualizarLista(obras);
            }

            @Override
            public void erro(String mensagem) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(MainActivity.this, mensagem, Toast.LENGTH_LONG).show();
            }
        });
    }

    // =========================
    // NAVEGAÇÃO (Intents explícitas)
    // =========================

    private void abrirDetalhe(Obra obra) {
        Intent intent = new Intent(this, ObraDetalheActivity.class);
        intent.putExtra(ObraDetalheActivity.EXTRA_OBRA_ID, obra.getId());
        startActivity(intent);
    }

    private void abrirExplorar(String categoria) {
        Intent intent = new Intent(this, ExplorarActivity.class);
        intent.putExtra(ExplorarActivity.EXTRA_CATEGORIA, categoria);
        startActivity(intent);
    }

    // =========================
    // MENUS
    // =========================

    private void abrirMenuFiltros() {
        PopupMenu menu = new PopupMenu(this, binding.btnFiltros);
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

    private void abrirMenuLocalizacao() {
        PopupMenu menu = new PopupMenu(this, binding.btnLocalizacao);
        menu.getMenu().add("Usar localização atual");
        menu.getMenu().add("Escolher outra localização");
        menu.setOnMenuItemClickListener(item -> {
            if ("Usar localização atual".contentEquals(item.getTitle())) {
                boolean precisa = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED;
                boolean aproximada = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED;
                if (precisa || aproximada) obterLocalizacaoAtual();
                else pedirLocalizacao.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION});
            } else {
                Toast.makeText(this, "A escolha manual da cidade será adicionada em seguida",
                        Toast.LENGTH_SHORT).show();
            }
            return true;
        });
        menu.show();
    }

    private void obterLocalizacaoAtual() {
        boolean precisa = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean aproximada = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (!precisa && !aproximada) {
            pedirLocalizacao.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
            return;
        }

        LocationManager gerenciador = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (gerenciador == null || !gerenciador.isLocationEnabled()) {
            restaurarTextoLocalizacao();
            Toast.makeText(this, "Ative a localização do dispositivo", Toast.LENGTH_LONG).show();
            return;
        }

        if (tokenLocalizacao != null) tokenLocalizacao.cancel();
        if (timeoutLocalizacao != null) handlerLocalizacao.removeCallbacks(timeoutLocalizacao);
        tokenLocalizacao = new CancellationTokenSource();
        CancellationTokenSource pedidoAtual = tokenLocalizacao;
        binding.btnLocalizacao.setText("Obtendo localização...");

        // Uma posição recente evita esperar uma nova leitura do GPS no emulador.
        try {
            fusedLocationClient.getLastLocation().addOnSuccessListener(this, ultima -> {
                if (tokenLocalizacao != pedidoAtual || isFinishing() || isDestroyed()) return;
                if (ultima != null && SystemClock.elapsedRealtimeNanos() - ultima.getElapsedRealtimeNanos()
                        <= 60_000_000_000L) {
                    concluirLocalizacao(pedidoAtual, ultima);
                } else {
                    solicitarLocalizacaoAtual(pedidoAtual, precisa);
                }
            }).addOnFailureListener(this, erro -> {
                if (tokenLocalizacao == pedidoAtual) solicitarLocalizacaoAtual(pedidoAtual, precisa);
            });
        } catch (SecurityException e) {
            finalizarErroLocalizacao(pedidoAtual, "Permissão de localização insuficiente");
        }
    }

    private void solicitarLocalizacaoAtual(CancellationTokenSource pedido, boolean precisa) {
        if (tokenLocalizacao != pedido) return;
        CurrentLocationRequest requisicao = new CurrentLocationRequest.Builder()
                .setPriority(precisa ? Priority.PRIORITY_HIGH_ACCURACY
                        : Priority.PRIORITY_BALANCED_POWER_ACCURACY)
                .setMaxUpdateAgeMillis(60_000)
                .setDurationMillis(15_000)
                .build();
        timeoutLocalizacao = () -> {
            if (tokenLocalizacao == pedido) {
                finalizarErroLocalizacao(pedido, "Tempo esgotado ao obter localização");
            }
        };
        handlerLocalizacao.postDelayed(timeoutLocalizacao, 16_000);
        try {
            fusedLocationClient.getCurrentLocation(requisicao, pedido.getToken())
                    .addOnSuccessListener(this, local -> {
                        if (tokenLocalizacao != pedido) return;
                        if (local == null) {
                            fusedLocationClient.getLastLocation()
                                    .addOnSuccessListener(this, ultimaLocalizacao -> {
                                        if (tokenLocalizacao != pedido) return;

                                        if (ultimaLocalizacao != null) {
                                            concluirLocalizacao(pedido, ultimaLocalizacao);
                                        } else {
                                            finalizarErroLocalizacao(
                                                    pedido,
                                                    "Não foi possível obter a localização"
                                            );
                                        }
                                    })
                                    .addOnFailureListener(this, erro -> {
                                        if (tokenLocalizacao != pedido) return;

                                        finalizarErroLocalizacao(
                                                pedido,
                                                "Erro ao recuperar localização"
                                        );
                                    });
                        } else {
                            concluirLocalizacao(pedido, local);
                        }
                    })
                    .addOnFailureListener(this, erro -> {
                        if (tokenLocalizacao == pedido)
                            finalizarErroLocalizacao(pedido, "Erro ao obter localização: " + erro.getMessage());
                    });
        } catch (SecurityException e) {
            finalizarErroLocalizacao(pedido, "Permissão de localização insuficiente");
        }
    }

    private void concluirLocalizacao(CancellationTokenSource pedido, Location local) {
        if (tokenLocalizacao != pedido || isFinishing() || isDestroyed()) return;
        if (timeoutLocalizacao != null) handlerLocalizacao.removeCallbacks(timeoutLocalizacao);
        tokenLocalizacao = null;
        binding.btnLocalizacao.setText("Identificando cidade...");
        mostrarCidade(local.getLatitude(), local.getLongitude());
    }

    private void finalizarErroLocalizacao(CancellationTokenSource pedido, String mensagem) {
        if (tokenLocalizacao != pedido || isFinishing() || isDestroyed()) return;
        if (timeoutLocalizacao != null) handlerLocalizacao.removeCallbacks(timeoutLocalizacao);
        pedido.cancel();
        tokenLocalizacao = null;
        restaurarTextoLocalizacao();
        Toast.makeText(this, mensagem, Toast.LENGTH_LONG).show();
    }

    private void mostrarCidade(double latitude, double longitude) {
        new Thread(() -> {
            String resultado = null;

            try {
                Geocoder geocoder = new Geocoder(
                        getApplicationContext(),
                        new Locale("pt", "BR")
                );

                if (!Geocoder.isPresent()) {
                    android.util.Log.e(
                            "AtelieLocalizacao",
                            "Serviço Geocoder indisponível no dispositivo"
                    );
                } else {
                    List<Address> enderecos =
                            geocoder.getFromLocation(latitude, longitude, 1);

                    if (enderecos != null && !enderecos.isEmpty()) {
                        Address endereco = enderecos.get(0);

                        String cidade = endereco.getLocality();

                        if (cidade == null || cidade.isEmpty()) {
                            cidade = endereco.getSubAdminArea();
                        }

                        String estado = endereco.getAdminArea();

                        if (cidade != null && !cidade.isEmpty()) {
                            resultado = cidade;

                            if (estado != null && !estado.isEmpty()) {
                                resultado += ", " + estado;
                            }
                        }
                    } else {
                        android.util.Log.e(
                                "AtelieLocalizacao",
                                "Geocoder retornou lista vazia"
                        );
                    }
                }

            } catch (Exception e) {
                android.util.Log.e(
                        "AtelieLocalizacao",
                        "Erro ao identificar cidade: " + e.getMessage(),
                        e
                );
            }

            final String cidadeEncontrada = resultado;

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;

                if (cidadeEncontrada != null) {
                    atualizarBotaoLocalizacao(cidadeEncontrada);
                } else {
                    restaurarTextoLocalizacao();

                    Toast.makeText(
                            this,
                            "Não foi possível identificar a cidade. Verifique o Logcat.",
                            Toast.LENGTH_LONG
                    ).show();
                }
            });
        }).start();
    }

    private void atualizarBotaoLocalizacao(String cidade) {
        binding.btnLocalizacao.setText("⌖  " + cidade + "  ▾");
        getSharedPreferences(PREFS_LOCALIZACAO, MODE_PRIVATE).edit()
                .putString(CHAVE_CIDADE, cidade).apply();
    }

    private void restaurarTextoLocalizacao() {
        String cidade = getSharedPreferences(PREFS_LOCALIZACAO, MODE_PRIVATE)
                .getString(CHAVE_CIDADE, null);
        binding.btnLocalizacao.setText(cidade == null || cidade.isEmpty()
                ? "⌖  Artistas próximos  ▾" : "⌖  " + cidade + "  ▾");
    }
}
