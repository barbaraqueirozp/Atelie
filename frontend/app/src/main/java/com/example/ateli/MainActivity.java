package com.example.ateli;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.example.ateli.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_NOME_USUARIO = "com.example.ateli.EXTRA_NOME_USUARIO";
    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        if (savedInstanceState == null) {
            abrirInicio();
        }

        binding.navInicio.setOnClickListener(v -> abrirInicio());
        binding.navExplorar.setOnClickListener(v -> abrirExplorar(ObraRepositorio.CATEGORIA_TODAS, null, false));
        binding.navAdicionar.setOnClickListener(v -> abrirPublicacao());
        binding.navFavoritos.setOnClickListener(v -> abrirFavoritos());
        binding.navPerfil.setOnClickListener(v -> abrirPerfil());
    }

    private void abrirInicio() {
        if (getSupportFragmentManager().findFragmentById(R.id.fragmentContainer) instanceof InicioFragment) {
            return;
        }
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.fragmentContainer, new InicioFragment())
                .commit();
    }

    public void abrirExplorar(String categoria, String busca, boolean brasil) {
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.fragmentContainer, ExplorarFragment.novo(categoria, busca, brasil))
                .commit();
    }

    private void abrirPerfil() {
        if (getSupportFragmentManager().findFragmentById(R.id.fragmentContainer) instanceof PerfilFragment) return;
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.fragmentContainer, new PerfilFragment())
                .commit();
    }

    private void abrirPublicacao() {
        if (Sessao.temAtelie(this)) {
            startActivity(new Intent(this, PublicarObraActivity.class));
        } else {
            new AlertDialog.Builder(this)
                    .setTitle("Quer começar a vender suas obras?")
                    .setMessage("Para publicar obras no Ateliê, você precisa cadastrar seu espaço de venda. Deseja fazer isso agora?")
                    .setNegativeButton("Agora não", (dialog, which) -> dialog.dismiss())
                    .setPositiveButton("Cadastrar meu ateliê", (dialog, which) ->
                            startActivity(new Intent(this, CadastroAtelieActivity.class)))
                    .show();
        }
    }
    private void abrirFavoritos() {

        if (getSupportFragmentManager()
                .findFragmentById(R.id.fragmentContainer)
                instanceof FavoritosFragment) {
            return;
        }

        getSupportFragmentManager()
                .beginTransaction()
                .setReorderingAllowed(true)
                .replace(
                        R.id.fragmentContainer,
                        new FavoritosFragment()
                )
                .commit();
    }
}
