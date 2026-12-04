package com.example.ateli;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.content.res.ColorStateList;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import com.example.ateli.databinding.ActivityMainBinding;
import com.example.ateli.ExplorarFragment;

public class MainActivity extends AppCompatActivity {
    public static final String EXTRA_NOME_USUARIO = "com.example.ateli.EXTRA_NOME_USUARIO";
    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        android.content.SharedPreferences prefs = getSharedPreferences("ConfiguracoesApp", MODE_PRIVATE);

        boolean isModoEscuro = prefs.getBoolean("modo_escuro", false);

        if (isModoEscuro) {

            androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(

                    androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES);

        } else {

            androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(

                    androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);

        }
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());


        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        binding.navInicio.setOnClickListener(v -> abrirInicio());
        binding.navExplorar.setOnClickListener(v -> abrirExplorar(ObraRepositorio.CATEGORIA_TODAS, null, false));
        binding.navAdicionar.setOnClickListener(v -> abrirPublicacao());
        binding.navFavoritos.setOnClickListener(v -> abrirFavoritos());
        binding.navPerfil.setOnClickListener(v -> abrirPerfil());
        if (getSupportFragmentManager().findFragmentById(R.id.fragmentContainer) == null) {
            abrirInicio();
        } else {
            atualizarBarra();
        }
    }

    private void abrirInicio() { abrirAba(new InicioFragment()); }
    private void abrirPerfil() { abrirAba(new PerfilFragment()); }
    private void abrirFavoritos() { abrirAba(new FavoritosFragment()); }

    private void abrirAba(Fragment destino) {
        Fragment atual = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
        if (atual != null && atual.getClass() == destino.getClass()) {
            atualizarBarra();
            return;
        }
        trocarFragment(destino);
    }

    public void abrirExplorar(String categoria, String busca, boolean brasil) {
        trocarFragment(ExplorarFragment.novo(categoria, busca, brasil));
    }

    private void trocarFragment(Fragment destino) {
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.fragmentContainer, destino)
                .runOnCommit(this::atualizarBarra)
                .commit();
    }

    private void atualizarBarra() {
        Fragment atual = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
        destacar(binding.navInicio, binding.iconeInicio, binding.labelInicio, atual instanceof InicioFragment);
        destacar(binding.navExplorar, binding.iconeExplorar, binding.labelExplorar, atual instanceof ExplorarFragment);
        destacar(binding.navFavoritos, binding.iconeFavoritos, binding.labelFavoritos, atual instanceof FavoritosFragment);
        destacar(binding.navPerfil, binding.iconePerfil, binding.labelPerfil, atual instanceof PerfilFragment);
    }

    private void destacar(View aba, ImageView icone, TextView label, boolean selecionada) {
        int cor = ContextCompat.getColor(this, selecionada ? R.color.coral : R.color.icone_inativo);
        aba.setSelected(selecionada);
        icone.setImageTintList(ColorStateList.valueOf(cor));
        label.setTextColor(cor);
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
}
