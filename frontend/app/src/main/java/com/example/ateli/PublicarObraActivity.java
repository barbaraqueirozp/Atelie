
package com.example.ateli;

import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.example.ateli.api.ApiClient;
import com.example.ateli.api.PublicarObraResponse;
import com.example.ateli.databinding.ActivityPublicarObraBinding;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PublicarObraActivity extends AppCompatActivity {

    // DADOS RECEBIDOS PARA EDIÇÃO

    public static final String EXTRA_ID_OBRA = "editar_id_obra";
    public static final String EXTRA_TITULO = "editar_titulo";
    public static final String EXTRA_DESCRICAO = "editar_descricao";
    public static final String EXTRA_CATEGORIA = "editar_categoria";
    public static final String EXTRA_PRECO = "editar_preco";
    public static final String EXTRA_DIMENSOES = "editar_dimensoes";
    public static final String EXTRA_IMAGEM = "editar_imagem";

    private static final String ESTADO_FOTO = "estado_foto";
    private static final String ESTADO_CAMERA = "estado_camera";
    private static final String ESTADO_CATEGORIA = "estado_categoria";

    private static final MediaType TEXTO =
            MediaType.parse("text/plain");

    private static final MediaType JPEG =
            MediaType.parse("image/jpeg");

    private ActivityPublicarObraBinding binding;

    private final ExecutorService segundoPlano =
            Executors.newSingleThreadExecutor();

    private int idUsuario;
    private int idObra = -1;

    private boolean modoEdicao = false;
    private boolean enviando = false;

    private String imagemAtual;
    private String dimensoesAtuais = "";

    private Uri fotoUri;
    private Uri cameraUri;

    // CÂMERA

    private final ActivityResultLauncher<Uri> tirarFoto =
            registerForActivityResult(
                    new ActivityResultContracts.TakePicture(),
                    sucesso -> {

                        if (Boolean.TRUE.equals(sucesso)
                                && cameraUri != null) {

                            mostrarFoto(cameraUri);
                        }
                    }
            );

    // GALERIA

    private final ActivityResultLauncher<PickVisualMediaRequest>
            escolherDaGaleria = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(),
            uri -> {

                if (uri != null) {
                    mostrarFoto(uri);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getSharedPreferences(
                CadastroActivity.PREFS_USUARIO,
                MODE_PRIVATE
        );

        idUsuario = prefs.getInt("id_usuario", -1);

        if (idUsuario == -1 || !Sessao.possuiToken(this)) {

            Toast.makeText(
                    this,
                    "Faça login para continuar",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        idObra = getIntent().getIntExtra(EXTRA_ID_OBRA, -1);

        modoEdicao = idObra > 0;

        imagemAtual = getIntent().getStringExtra(EXTRA_IMAGEM);

        dimensoesAtuais = getIntent().getStringExtra(
                EXTRA_DIMENSOES
        );

        EdgeToEdge.enable(this);

        binding = ActivityPublicarObraBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(
                binding.main,
                (v, insets) -> {

                    Insets barras = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                                    | WindowInsetsCompat.Type.ime()
                    );

                    v.setPadding(
                            barras.left,
                            barras.top,
                            barras.right,
                            barras.bottom
                    );

                    return insets;
                }
        );

        ViewCompat.requestApplyInsets(binding.main);

        if (modoEdicao) {

            configurarModoEdicao();

            if (savedInstanceState == null) {
                preencherFormulario();
            }

            mostrarImagemAtual();
        }

        if (savedInstanceState != null) {

            cameraUri = savedInstanceState.getParcelable(
                    ESTADO_CAMERA
            );

            Uri salva = savedInstanceState.getParcelable(
                    ESTADO_FOTO
            );

            if (salva != null) {
                mostrarFoto(salva);
            }

            int categoriaSalva = savedInstanceState.getInt(
                    ESTADO_CATEGORIA,
                    View.NO_ID
            );

            if (categoriaSalva != View.NO_ID) {
                binding.grupoCategoria.check(categoriaSalva);
            }
        }

        binding.btnVoltar.setOnClickListener(v -> {

            if (!enviando) {
                finish();
            }
        });

        binding.areaFoto.setOnClickListener(
                v -> abrirCamera()
        );

        binding.btnCamera.setOnClickListener(
                v -> abrirCamera()
        );

        binding.btnGaleria.setOnClickListener(v -> {

            if (enviando) return;

            escolherDaGaleria.launch(
                    new PickVisualMediaRequest.Builder()
                            .setMediaType(
                                    ActivityResultContracts
                                            .PickVisualMedia
                                            .ImageOnly.INSTANCE
                            )
                            .build()
            );
        });

        binding.btnPublicar.setOnClickListener(
                v -> salvarObra()
        );
    }

    // =========================
    // MODO EDIÇÃO
    // =========================

    private void configurarModoEdicao() {

        binding.txtTopoFormulario.setText(
                "Editar publicação"
        );

        binding.txtTituloFormulario.setText(
                "Editar obra"
        );

        binding.txtSubtituloFormulario.setText(
                "Atualize as informações da sua obra."
        );

        binding.btnPublicar.setText(
                "Salvar alterações"
        );

        binding.txtSemFoto.setText(
                "Toque para adicionar uma nova foto"
        );
    }

    private void preencherFormulario() {

        binding.edtTitulo.setText(
                getIntent().getStringExtra(EXTRA_TITULO)
        );

        binding.edtDescricao.setText(
                getIntent().getStringExtra(EXTRA_DESCRICAO)
        );

        String preco = getIntent().getStringExtra(EXTRA_PRECO);

        binding.edtPreco.setText(preco);

        selecionarCategoria(
                getIntent().getStringExtra(EXTRA_CATEGORIA)
        );
    }

    private void selecionarCategoria(String categoria) {

        if (categoria == null) return;

        if (ObraRepositorio.PINTURA.equalsIgnoreCase(categoria)) {

            binding.grupoCategoria.check(R.id.chipPintura);

        } else if (ObraRepositorio.ESCULTURA
                .equalsIgnoreCase(categoria)) {

            binding.grupoCategoria.check(R.id.chipEscultura);

        } else if (ObraRepositorio.FOTOGRAFIA
                .equalsIgnoreCase(categoria)) {

            binding.grupoCategoria.check(R.id.chipFotografia);

        } else if (ObraRepositorio.DIGITAL
                .equalsIgnoreCase(categoria)) {

            binding.grupoCategoria.check(R.id.chipDigital);
        }
    }

    private void mostrarImagemAtual() {

        if (imagemAtual == null
                || imagemAtual.trim().isEmpty()) {

            return;
        }

        binding.txtSemFoto.setVisibility(View.GONE);

        binding.imgFoto.setVisibility(View.VISIBLE);

        Glide.with(this)
                .load(imagemAtual)
                .centerCrop()
                .into(binding.imgFoto);
    }

    // =========================
    // CICLO DE VIDA
    // =========================

    @Override
    protected void onSaveInstanceState(
            @NonNull Bundle outState
    ) {

        super.onSaveInstanceState(outState);

        outState.putParcelable(ESTADO_FOTO, fotoUri);

        outState.putParcelable(ESTADO_CAMERA, cameraUri);

        if (binding != null) {

            outState.putInt(
                    ESTADO_CATEGORIA,
                    binding.grupoCategoria.getCheckedChipId()
            );
        }
    }

    @Override
    protected void onDestroy() {

        segundoPlano.shutdown();

        super.onDestroy();
    }

    // =========================
    // FOTO
    // =========================

    private void abrirCamera() {

        if (enviando) return;

        try {

            File arquivo = Fotos.novoArquivoCamera(this);

            cameraUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    arquivo
            );

            tirarFoto.launch(cameraUri);

        } catch (IOException | IllegalArgumentException e) {

            Toast.makeText(
                    this,
                    "Não foi possível abrir a câmera",
                    Toast.LENGTH_SHORT
            ).show();

        } catch (android.content.ActivityNotFoundException e) {

            Toast.makeText(
                    this,
                    "Nenhum app de câmera encontrado",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void mostrarFoto(Uri uri) {

        if (binding == null
                || isFinishing()
                || isDestroyed()) {

            return;
        }

        fotoUri = uri;

        binding.txtSemFoto.setVisibility(View.GONE);

        binding.imgFoto.setVisibility(View.VISIBLE);

        Glide.with(this)
                .load(uri)
                .centerCrop()
                .into(binding.imgFoto);
    }

    // =========================
    // SALVAR
    // =========================

    private void salvarObra() {

        if (enviando) return;

        String titulo = texto(binding.edtTitulo);

        String descricao = texto(binding.edtDescricao);

        String categoria = categoriaSelecionada();

        String dimensoes = modoEdicao
                ? dimensoesAtuais
                : "";

        BigDecimal preco = lerPreco(
                texto(binding.edtPreco)
        );

        // Foto obrigatória apenas na publicação.

        if (!modoEdicao && fotoUri == null) {

            Toast.makeText(
                    this,
                    "Adicione uma foto da obra",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (titulo.isEmpty()) {

            binding.edtTitulo.setError("Digite o título");

            binding.edtTitulo.requestFocus();

            return;
        }

        if (preco == null
                || preco.compareTo(BigDecimal.ZERO) <= 0) {

            binding.edtPreco.setError("Preço inválido");

            binding.edtPreco.requestFocus();

            return;
        }

        if (categoria == null) {

            Toast.makeText(
                    this,
                    "Escolha a categoria",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        carregando(true);

        // Edição sem trocar a imagem.

        if (modoEdicao && fotoUri == null) {

            enviar(
                    null,
                    titulo,
                    descricao,
                    categoria,
                    preco,
                    dimensoes
            );

            return;
        }

        // Comprime apenas quando uma foto foi escolhida.

        Uri origem = fotoUri;

        segundoPlano.execute(() -> {

            try {

                File foto = Fotos.comprimir(
                        getApplicationContext(),
                        origem
                );

                runOnUiThread(() -> enviar(
                        foto,
                        titulo,
                        descricao,
                        categoria,
                        preco,
                        dimensoes
                ));

            } catch (IOException | RuntimeException e) {

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    carregando(false);

                    Toast.makeText(
                            this,
                            "Não foi possível ler a foto",
                            Toast.LENGTH_SHORT
                    ).show();
                });
            }
        });
    }

    private void enviar(
            File foto,
            String titulo,
            String descricao,
            String categoria,
            BigDecimal preco,
            String dimensoes
    ) {

        if (isFinishing() || isDestroyed()) {

            apagarArquivoTemporario(foto);

            return;
        }

        MultipartBody.Part parteFoto = null;

        if (foto != null) {

            parteFoto = MultipartBody.Part.createFormData(
                    "foto",
                    foto.getName(),
                    RequestBody.create(JPEG, foto)
            );
        }

        if (modoEdicao) {

            enviarEdicao(
                    foto,
                    parteFoto,
                    titulo,
                    descricao,
                    categoria,
                    preco,
                    dimensoes
            );

        } else {

            enviarPublicacao(
                    foto,
                    parteFoto,
                    titulo,
                    descricao,
                    categoria,
                    preco,
                    dimensoes
            );
        }
    }

    // =========================
    // EDITAR - PUT
    // =========================

    private void enviarEdicao(
            File foto,
            MultipartBody.Part parteFoto,
            String titulo,
            String descricao,
            String categoria,
            BigDecimal preco,
            String dimensoes
    ) {

        ObraRepositorio.editarObra(
                idObra,
                parte(titulo),
                parte(descricao),
                parte(categoria),
                parte(preco.toPlainString()),
                parte(dimensoes),
                parteFoto,

                new ObraRepositorio.Resultado<Map<String, Object>>() {

                    @Override
                    public void sucesso(Map<String, Object> dado) {

                        apagarArquivoTemporario(foto);

                        finalizarComSucesso(
                                "Alterações salvas com sucesso!"
                        );
                    }

                    @Override
                    public void erro(String mensagem) {

                        apagarArquivoTemporario(foto);

                        mostrarErro(mensagem);
                    }
                }
        );
    }

    // =========================
    // PUBLICAR - POST
    // =========================

    private void enviarPublicacao(
            File foto,
            MultipartBody.Part parteFoto,
            String titulo,
            String descricao,
            String categoria,
            BigDecimal preco,
            String dimensoes
    ) {

        ApiClient.get().publicarObra(
                parte(String.valueOf(idUsuario)),
                parte(titulo),
                parte(descricao),
                parte(categoria),
                parte(preco.toPlainString()),
                parte(dimensoes),
                parteFoto

        ).enqueue(new Callback<PublicarObraResponse>() {

            @Override
            public void onResponse(
                    @NonNull Call<PublicarObraResponse> call,
                    @NonNull Response<PublicarObraResponse> resposta
            ) {

                apagarArquivoTemporario(foto);

                if (resposta.isSuccessful()) {

                    finalizarComSucesso("Obra enviada!");

                } else {

                    mostrarErro(
                            ApiClient.mensagemDeErro(
                                    resposta,
                                    "Não foi possível publicar"
                            )
                    );
                }
            }

            @Override
            public void onFailure(
                    @NonNull Call<PublicarObraResponse> call,
                    @NonNull Throwable t
            ) {

                apagarArquivoTemporario(foto);

                mostrarErro(
                        "Sem conexão com o servidor. "
                                + "A API está rodando?"
                );
            }
        });
    }

    // =========================
    // RESULTADOS
    // =========================

    private void finalizarComSucesso(String mensagem) {

        if (isFinishing() || isDestroyed()) return;

        carregando(false);

        Toast.makeText(
                this,
                mensagem,
                Toast.LENGTH_SHORT
        ).show();

        setResult(RESULT_OK);

        finish();
    }

    private void mostrarErro(String mensagem) {

        if (isFinishing() || isDestroyed()) return;

        carregando(false);

        Toast.makeText(
                this,
                mensagem,
                Toast.LENGTH_LONG
        ).show();
    }

    private void apagarArquivoTemporario(File foto) {

        if (foto != null) {
            foto.delete();
        }
    }

    // =========================
    // AUXILIARES
    // =========================

    private void carregando(boolean sim) {

        enviando = sim;

        binding.btnPublicar.setEnabled(!sim);

        if (sim) {

            binding.btnPublicar.setText(
                    modoEdicao ? "Salvando..." : "Enviando..."
            );

        } else {

            binding.btnPublicar.setText(
                    modoEdicao
                            ? "Salvar alterações"
                            : "Enviar para curadoria"
            );
        }

        binding.btnVoltar.setEnabled(!sim);
        binding.btnCamera.setEnabled(!sim);
        binding.btnGaleria.setEnabled(!sim);
        binding.areaFoto.setEnabled(!sim);

        binding.edtTitulo.setEnabled(!sim);
        binding.edtDescricao.setEnabled(!sim);
        binding.edtPreco.setEnabled(!sim);

        binding.chipPintura.setEnabled(!sim);
        binding.chipEscultura.setEnabled(!sim);
        binding.chipFotografia.setEnabled(!sim);
        binding.chipDigital.setEnabled(!sim);
    }

    private String categoriaSelecionada() {

        int id = binding.grupoCategoria.getCheckedChipId();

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

    private static BigDecimal lerPreco(String texto) {

        if (texto.isEmpty()) return null;

        String normalizado = texto.contains(",")
                ? texto.replace(".", "").replace(",", ".")
                : texto;

        try {

            return new BigDecimal(normalizado);

        } catch (NumberFormatException e) {

            return null;
        }
    }

    private static RequestBody parte(String valor) {

        return RequestBody.create(
                TEXTO,
                valor == null ? "" : valor
        );
    }

    private static String texto(EditText campo) {

        Editable editable = campo.getText();

        return editable == null
                ? ""
                : editable.toString().trim();
    }
}
