package com.example.ateli.api;

/** Resposta da API no cadastro e no login. */
public class UsuarioResponse {

    public int idUsuario;
    public String nomeCompleto;
    public String email;
    public String cidade;
    public String estado;
    public String tipoConta;
    public boolean temAtelie;
    public String token;
}