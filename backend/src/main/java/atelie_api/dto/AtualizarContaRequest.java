package atelie_api.dto;

public record AtualizarContaRequest(
        String nomeCompleto, String email, String telefone,
        String logradouro, String numero, String complemento,
        String bairro, String cidade, String estado, String cep
) { }
