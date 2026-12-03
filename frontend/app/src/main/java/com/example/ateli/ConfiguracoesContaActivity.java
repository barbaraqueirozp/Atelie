package com.example.ateli;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.example.ateli.api.AlterarSenhaRequest;
import com.example.ateli.api.ApiClient;
import com.example.ateli.api.AtualizarContaRequest;
import com.example.ateli.api.ConfiguracoesResponse;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ConfiguracoesContaActivity extends AppCompatActivity {
    private int idUsuario;
    private EditText nome, cpf, nascimento, email, telefone, cep, logradouro, numero,
            complemento, bairro, cidade, estado, senhaAtual, novaSenha, confirmarSenha;
    private Button salvar, alterarSenha, sair;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_configuracoes_conta);
        idUsuario = Sessao.idUsuario(this);
        if (idUsuario == -1 || !Sessao.possuiToken(this)) { irParaLogin(); return; }
        nome = findViewById(R.id.edtNome); cpf = findViewById(R.id.edtCpf);
        nascimento = findViewById(R.id.edtNascimento); email = findViewById(R.id.edtEmail);
        telefone = findViewById(R.id.edtTelefone); cep = findViewById(R.id.edtCep);
        logradouro = findViewById(R.id.edtLogradouro); numero = findViewById(R.id.edtNumero);
        complemento = findViewById(R.id.edtComplemento); bairro = findViewById(R.id.edtBairro);
        cidade = findViewById(R.id.edtCidade); estado = findViewById(R.id.edtEstado);
        senhaAtual = findViewById(R.id.edtSenhaAtual); novaSenha = findViewById(R.id.edtNovaSenha);
        confirmarSenha = findViewById(R.id.edtConfirmarSenha);
        salvar = findViewById(R.id.btnSalvar); alterarSenha = findViewById(R.id.btnAlterarSenha);
        sair = findViewById(R.id.btnSair);
        findViewById(R.id.btnVoltar).setOnClickListener(v -> finish());
        salvar.setOnClickListener(v -> salvarDados());
        alterarSenha.setOnClickListener(v -> salvarNovaSenha());
        sair.setOnClickListener(v -> { Sessao.sair(this); irParaLogin(); });
        carregarDados();
    }

    private void carregarDados() {
        ApiClient.get().buscarConfiguracoes(idUsuario).enqueue(new Callback<ConfiguracoesResponse>() {
            @Override public void onResponse(@NonNull Call<ConfiguracoesResponse> c, @NonNull Response<ConfiguracoesResponse> r) {
                if (isFinishing()) return;
                if (!r.isSuccessful() || r.body() == null) { aviso(ApiClient.mensagemDeErro(r, "Não foi possível carregar seus dados.")); return; }
                ConfiguracoesResponse d = r.body();
                preencher(nome, d.nomeCompleto); preencher(cpf, d.cpf); preencher(nascimento, d.dataNascimento);
                preencher(email, d.email); preencher(telefone, d.telefone); preencher(cep, d.cep);
                preencher(logradouro, d.logradouro); preencher(numero, d.numero); preencher(complemento, d.complemento);
                preencher(bairro, d.bairro); preencher(cidade, d.cidade); preencher(estado, d.estado);
            }
            @Override public void onFailure(@NonNull Call<ConfiguracoesResponse> c, @NonNull Throwable t) { aviso("Sem conexão com o servidor."); }
        });
    }

    private void salvarDados() {
        if (valor(nome).isEmpty() || valor(email).isEmpty()) { aviso("Nome e e-mail são obrigatórios."); return; }
        AtualizarContaRequest d = new AtualizarContaRequest();
        d.nomeCompleto = valor(nome); d.email = valor(email); d.telefone = valor(telefone);
        d.cep = valor(cep); d.logradouro = valor(logradouro); d.numero = valor(numero);
        d.complemento = valor(complemento); d.bairro = valor(bairro); d.cidade = valor(cidade); d.estado = valor(estado);
        bloquear(true);
        ApiClient.get().atualizarConfiguracoes(idUsuario, d).enqueue(new Callback<ConfiguracoesResponse>() {
            @Override public void onResponse(@NonNull Call<ConfiguracoesResponse> c, @NonNull Response<ConfiguracoesResponse> r) {
                bloquear(false);
                if (!r.isSuccessful() || r.body() == null) { aviso(ApiClient.mensagemDeErro(r, "Não foi possível salvar as alterações.")); return; }
                Sessao.atualizarDados(thisActivity(), r.body().nomeCompleto, r.body().email);
                aviso("Dados atualizados com sucesso.");
            }
            @Override public void onFailure(@NonNull Call<ConfiguracoesResponse> c, @NonNull Throwable t) { bloquear(false); aviso("Sem conexão. Tente novamente."); }
        });
    }

    private void salvarNovaSenha() {
        String atual = valor(senhaAtual), nova = valor(novaSenha), confirmar = valor(confirmarSenha);
        if (atual.isEmpty() || nova.isEmpty() || confirmar.isEmpty()) { aviso("Preencha os três campos de senha."); return; }
        if (nova.length() < 8) { aviso("A nova senha deve ter pelo menos 8 caracteres."); return; }
        if (!nova.equals(confirmar)) { aviso("A confirmação não corresponde à nova senha."); return; }
        bloquear(true);
        ApiClient.get().alterarSenha(idUsuario, new AlterarSenhaRequest(atual, nova)).enqueue(new Callback<Void>() {
            @Override public void onResponse(@NonNull Call<Void> c, @NonNull Response<Void> r) {
                bloquear(false);
                if (!r.isSuccessful()) {
    aviso("HTTP " + r.code() + " - " +
            ApiClient.mensagemDeErro(
                    r, "Erro ao alterar a senha."));
    return;
}
                senhaAtual.setText(""); novaSenha.setText(""); confirmarSenha.setText(""); aviso("Senha alterada com sucesso.");
            }
            @Override public void onFailure(@NonNull Call<Void> c, @NonNull Throwable t) { bloquear(false); aviso("Sem conexão. Tente novamente."); }
        });
    }

    private void bloquear(boolean b) { salvar.setEnabled(!b); alterarSenha.setEnabled(!b); }
    private String valor(EditText e) { return e.getText().toString().trim(); }
    private void preencher(EditText e, String s) { e.setText(s == null ? "" : s); }
    private void aviso(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    private ConfiguracoesContaActivity thisActivity() { return this; }
    private void irParaLogin() {
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i); finish();
    }
}
