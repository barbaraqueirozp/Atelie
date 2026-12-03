package com.example.ateli.api;

public class AlterarSenhaRequest {
    public String senhaAtual, novaSenha;
    public AlterarSenhaRequest(String atual, String nova) { senhaAtual = atual; novaSenha = nova; }
}
