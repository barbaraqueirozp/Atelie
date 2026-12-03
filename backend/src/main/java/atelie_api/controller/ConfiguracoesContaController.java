package atelie_api.controller;

import atelie_api.dto.AlterarSenhaRequest;
import atelie_api.dto.AtualizarContaRequest;
import atelie_api.dto.ConfiguracoesResponse;
import atelie_api.model.Usuario;
import atelie_api.repository.UsuarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@RestController
@RequestMapping("/usuarios/{id}")
public class ConfiguracoesContaController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public ConfiguracoesContaController(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    private Usuario validarUsuario(Integer id, Jwt jwt) {

        if (jwt == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario nao autenticado");
        }

        if (!String.valueOf(id).equals(jwt.getSubject())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Acesso nao permitido");
        }

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Usuario nao encontrado"));

        if (!"ativo".equals(usuario.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Conta indisponivel");
        }

        return usuario;
    }

    @GetMapping("/configuracoes")
    @Transactional(readOnly = true)
    public ConfiguracoesResponse buscarConfiguracoes(
            @PathVariable("id") Integer id,
            @AuthenticationPrincipal Jwt jwt) {

        Usuario usuario = validarUsuario(id, jwt);

        return ConfiguracoesResponse.de(usuario);
    }

    @PutMapping("/configuracoes")
    @Transactional
    public ConfiguracoesResponse atualizarConfiguracoes(
            @PathVariable("id") Integer id,
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AtualizarContaRequest dados) {

        Usuario usuario = validarUsuario(id, jwt);

        String nome = limpar(dados.nomeCompleto());
        String email = limpar(dados.email());

        if (nome == null || nome.length() < 2
                || nome.length() > 200) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe um nome valido");
        }

        if (email == null || email.length() > 150
                || !email.matches(
                        "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe um email valido");
        }

        email = email.toLowerCase(Locale.ROOT);

        Usuario outro = usuarioRepository
                .findByEmailIgnoreCase(email)
                .orElse(null);

        if (outro != null
                && !outro.getIdUsuario().equals(id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email ja cadastrado");
        }

        String estado = limpar(dados.estado());

        if (estado != null) {

            estado = estado.toUpperCase(Locale.ROOT);

            if (!estado.matches(
                    "AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO")) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Estado invalido");
            }
        }

        usuario.setNomeCompleto(nome);
        usuario.setEmail(email);
        usuario.setTelefone(limpar(dados.telefone()));
        usuario.setLogradouro(limpar(dados.logradouro()));
        usuario.setNumero(limpar(dados.numero()));
        usuario.setComplemento(limpar(dados.complemento()));
        usuario.setBairro(limpar(dados.bairro()));
        usuario.setCidade(limpar(dados.cidade()));
        usuario.setEstado(estado);
        usuario.setCep(limpar(dados.cep()));

        try {

            usuarioRepository.saveAndFlush(usuario);

        } catch (DataIntegrityViolationException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Dados invalidos ou em conflito com outro cadastro");
        }

        return ConfiguracoesResponse.de(usuario);
    }

    @PatchMapping("/senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void alterarSenha(
            @PathVariable("id") Integer id,
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AlterarSenhaRequest dados) {

        Usuario usuario = validarUsuario(id, jwt);

        String senhaAtual = dados.senhaAtual();
        String novaSenha = dados.novaSenha();

        if (senhaAtual == null || senhaAtual.isBlank()
                || senhaAtual.getBytes(
                        StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe uma senha atual valida");
        }

        if (!passwordEncoder.matches(
                senhaAtual, usuario.getSenha())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Senha atual incorreta");
        }

        if (novaSenha == null
                || novaSenha.isBlank()
                || novaSenha.length() < 8
                || novaSenha.getBytes(
                        StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A nova senha deve ter pelo menos 8 caracteres e no maximo 72 bytes");
        }

        if (passwordEncoder.matches(
                novaSenha, usuario.getSenha())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A nova senha deve ser diferente da atual");
        }

        usuario.setSenha(
                passwordEncoder.encode(novaSenha));

        usuarioRepository.saveAndFlush(usuario);
    }

    private String limpar(String valor) {

        if (valor == null || valor.isBlank()) {
            return null;
        }

        return valor.strip();
    }
}