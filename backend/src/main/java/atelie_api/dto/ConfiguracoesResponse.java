package atelie_api.dto;

import atelie_api.model.Usuario;
import java.time.LocalDate;

public record ConfiguracoesResponse(
        Integer idUsuario, String nomeCompleto, String cpf, String email,
        String telefone, String logradouro, String numero, String complemento,
        String bairro, String cidade, String estado, String cep,
        LocalDate dataNascimento, String tipoConta
) {
    public static ConfiguracoesResponse de(Usuario u) {
        return new ConfiguracoesResponse(u.getIdUsuario(), u.getNomeCompleto(),
                u.getCpf(), u.getEmail(), u.getTelefone(), u.getLogradouro(),
                u.getNumero(), u.getComplemento(), u.getBairro(), u.getCidade(),
                u.getEstado(), u.getCep(), u.getDataNascimento(), u.getTipoConta());
    }
}
