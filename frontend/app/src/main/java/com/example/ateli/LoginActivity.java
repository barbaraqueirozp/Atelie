package com.example.ateli;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ateli.api.ApiClient;
import com.example.ateli.api.LoginRequest;
import com.example.ateli.api.UsuarioResponse;

import com.example.ateli.databinding.ActivityLoginBinding;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import com.example.ateli.api.PerfilResponse;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;

    /**
     * Abre o Cadastro e recebe de volta o e-mail cadastrado (Intent de resultado),
     * já preenchendo o campo de login.
     */
    private final ActivityResultLauncher<Intent> cadastroLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String emailCadastrado =
                            result.getData().getStringExtra(CadastroActivity.EXTRA_EMAIL);
                    if (emailCadastrado != null) {
                        binding.edtEmail.setText(emailCadastrado);
                        binding.edtSenha.requestFocus();
                        Toast.makeText(this,
                                "Cadastro realizado! Agora é só digitar sua senha.",
                                Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        verificarSessaoExistente();

        binding.btnEntrar.setOnClickListener(v -> fazerLogin());

        binding.btnCriarConta.setOnClickListener(v ->
                cadastroLauncher.launch(new Intent(this, CadastroActivity.class)));

        binding.btnEsqueciSenha.setOnClickListener(v ->
                Toast.makeText(this, "Recuperação de senha", Toast.LENGTH_SHORT).show());
    }


    private void verificarSessaoExistente() {

        int idUsuario = Sessao.idUsuario(this);

        if (idUsuario <= 0 || !Sessao.possuiToken(this)) {
            Sessao.sair(this);
            return;
        }

        binding.btnEntrar.setEnabled(false);
        binding.btnCriarConta.setEnabled(false);

        ApiClient.get().buscarPerfil(idUsuario)
                .enqueue(new Callback<PerfilResponse>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<PerfilResponse> call,
                            @NonNull Response<PerfilResponse> resposta
                    ) {

                        if (isFinishing() || isDestroyed()) return;

                        binding.btnEntrar.setEnabled(true);
                        binding.btnCriarConta.setEnabled(true);

                        if (resposta.isSuccessful()
                                && resposta.body() != null
                                && Sessao.possuiToken(LoginActivity.this)) {

                            Intent intent = new Intent(
                                    LoginActivity.this,
                                    MainActivity.class
                            );

                            intent.putExtra(
                                    MainActivity.EXTRA_NOME_USUARIO,
                                    Sessao.nome(LoginActivity.this)
                            );

                            startActivity(intent);
                            finish();

                        } else if (resposta.code() == 401
                                || resposta.code() == 403) {

                            Sessao.sair(LoginActivity.this);

                        } else {

                            Toast.makeText(
                                    LoginActivity.this,
                                    "Não foi possível verificar sua sessão.",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<PerfilResponse> call,
                            @NonNull Throwable t
                    ) {

                        if (isFinishing() || isDestroyed()) return;

                        binding.btnEntrar.setEnabled(true);
                        binding.btnCriarConta.setEnabled(true);

                        Toast.makeText(
                                LoginActivity.this,
                                "Sem conexão. Tente novamente.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void fazerLogin() {
        binding.tilEmail.setError(null);
        binding.tilSenha.setError(null);

        String email = texto(binding.edtEmail.getText()).trim();
        String senha = texto(binding.edtSenha.getText());

        if (email.isEmpty()) {
            binding.tilEmail.setError("Digite seu e-mail");
            binding.edtEmail.requestFocus();
            return;
        }

        if (senha.isEmpty()) {
            binding.tilSenha.setError("Digite sua senha");
            binding.edtSenha.requestFocus();
            return;
        }

        // Confere e-mail e senha na API (que compara com o hash salvo no banco)
        binding.btnEntrar.setEnabled(false);
        ApiClient.get().login(new LoginRequest(email, senha)).enqueue(new Callback<UsuarioResponse>() {
            @Override
            public void onResponse(@NonNull Call<UsuarioResponse> call,
                                   @NonNull Response<UsuarioResponse> resposta) {
                if (isFinishing() || isDestroyed()) return;
                binding.btnEntrar.setEnabled(true);

                if (resposta.isSuccessful() && resposta.body() != null) {
                    UsuarioResponse usuario = resposta.body();

                    // Verifica se a API retornou o token JWT
                    if (usuario.token == null || usuario.token.trim().isEmpty()) {
                        Toast.makeText(
                                LoginActivity.this,
                                "Erro de autenticação: token não recebido.",
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    // Guarda os dados da sessão e o token JWT criptografado
                    try {

                        Sessao.salvar(LoginActivity.this, usuario);

                    } catch (IllegalStateException e) {

                        Toast.makeText(
                                LoginActivity.this,
                                "Não foi possível proteger sua sessão. Tente novamente.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }
                    Toast.makeText(LoginActivity.this, "Login realizado com sucesso!",
                            Toast.LENGTH_SHORT).show();

                    // Intent explícita levando o nome do usuário para a tela principal
                    Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                    intent.putExtra(MainActivity.EXTRA_NOME_USUARIO, usuario.nomeCompleto);
                    startActivity(intent);
                    finish();
                } else {
                    binding.tilSenha.setError(
                            ApiClient.mensagemDeErro(resposta, "E-mail ou senha incorretos"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<UsuarioResponse> call, @NonNull Throwable t) {
                if (isFinishing() || isDestroyed()) return;
                binding.btnEntrar.setEnabled(true);
                Toast.makeText(LoginActivity.this,
                        "Sem conexão com o servidor. A API está rodando?",
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    /** getText() pode retornar null — este método evita NullPointerException. */
    private static String texto(Editable editable) {
        return editable == null ? "" : editable.toString();
    }
}
