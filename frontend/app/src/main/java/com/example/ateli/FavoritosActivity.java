package com.example.ateli;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import com.example.ateli.databinding.ActivityFavoritosBinding;
import java.util.ArrayList;
import java.util.List;
public class FavoritosActivity extends AppCompatActivity {
    private ActivityFavoritosBinding binding;
    private FavoritoAdapter adapter;
    private final List<Obra> carregadas = new ArrayList<>();
    // TODO: troque pela cidade/estado reais do usuário
    private  String cidade = "";
    private  String estado = "";
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityFavoritosBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        String salva = getSharedPreferences("localizacao_atelie", MODE_PRIVATE)
                .getString("cidade_selecionada", null);
        if (salva != null && !salva.isEmpty()) {
            String[] partes = salva.split(",\\s*");
            cidade = partes[0];
            estado = partes.length > 1 ? partes[1] : "";
        }
        String local = estado.isEmpty() ? cidade : cidade + ", " + estado;
        if (cidade.isEmpty()) local = "Todo o Brasil";
        binding.txtLocalizacao.setText(local);
        binding.txtObrasDisponiveis.setText("Obras disponíveis em " + local + ".");
        adapter = new FavoritoAdapter(new ArrayList<>(), this::remover);
        binding.recyclerFavoritos.setLayoutManager(new GridLayoutManager(this, 2));
        binding.recyclerFavoritos.setAdapter(adapter);
        binding.chipsTipo.setOnCheckedStateChangeListener((g, ids) -> carregar());
        binding.chipsAlcance.setOnCheckedStateChangeListener((g, ids) -> aplicarAlcance());
    }
    @Override
    protected void onResume() {
        super.onResume();
        carregar();
    }
    private String categoriaSelecionada() {
        int id = binding.chipsTipo.getCheckedChipId();
        if (id == R.id.chipPintura) return ObraRepositorio.PINTURA;
        if (id == R.id.chipEscultura) return ObraRepositorio.ESCULTURA;
        if (id == R.id.chipFotografia) return ObraRepositorio.FOTOGRAFIA;
        return ObraRepositorio.CATEGORIA_TODAS;
    }
    private void carregar() {
        ObraRepositorio.listarFavoritos(this, categoriaSelecionada(),
                new ObraRepositorio.Resultado<List<Obra>>() {
                    @Override
                    public void sucesso(List<Obra> dado) {
                        carregadas.clear();
                        carregadas.addAll(dado);
                        aplicarAlcance();
                    }
                    @Override
                    public void erro(String mensagem) {
                        Toast.makeText(FavoritosActivity.this, mensagem, Toast.LENGTH_SHORT).show();
                    }
                });
    }
    private void aplicarAlcance() {
        boolean pertoDeMim = binding.chipsAlcance.getCheckedChipId() == R.id.chipPertoDeMim;
        List<Obra> lista = new ArrayList<>();
        for (Obra o : carregadas) {
            if (!pertoDeMim || cidade.equalsIgnoreCase(o.getCidade())) lista.add(o);
        }
        adapter.atualizarLista(lista);
        int qtd = lista.size();
        binding.txtContador.setText(qtd + (qtd == 1 ? " obra" : " obras"));
    }
    private void remover(Obra obra) {
        Favoritos.remover(this, obra.getId());
        carregadas.remove(obra);
        aplicarAlcance();
    }
}