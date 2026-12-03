package atelie_api.controller;

import atelie_api.service.ChatService;

import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    public record ConversaRequest(
            Integer idDestinatario) {}

    public record MensagemRequest(
            String texto) {}

    public record LeituraRequest(
            Integer ateIdMensagem) {}

    @PostMapping("/conversas")
    public Map<String, Object> iniciarConversa(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody ConversaRequest request) {

        return chatService.iniciarConversa(
                jwt,
                request.idDestinatario());
    }

    @GetMapping("/conversas")
    public List<Map<String, Object>> listarConversas(
            @AuthenticationPrincipal Jwt jwt) {

        return chatService.listarConversas(jwt);
    }

    @GetMapping("/conversas/{id}/mensagens")
    public List<Map<String, Object>> listarMensagens(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") int id) {

        return chatService.listarMensagens(jwt, id);
    }

    @PostMapping("/conversas/{id}/mensagens")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> enviarMensagem(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") int id,
            @RequestBody MensagemRequest request) {

        return chatService.enviarMensagem(
                jwt,
                id,
                request.texto());
    }

    @PatchMapping("/conversas/{id}/lidas")
    public Map<String, Object> marcarComoLidas(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") int id,
            @RequestBody LeituraRequest request) {

        return chatService.marcarComoLidas(
                jwt, id, request.ateIdMensagem());
    }

    @GetMapping("/nao-lidas")
    public Map<String, Object> contarNaoLidas(
            @AuthenticationPrincipal Jwt jwt) {

        return chatService.contarNaoLidas(jwt);
    }
}