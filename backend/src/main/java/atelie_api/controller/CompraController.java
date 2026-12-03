package atelie_api.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import atelie_api.dto.CompraRequest;
import atelie_api.dto.CompraResponse;
import atelie_api.dto.HistoricoCompraResponse;
import atelie_api.dto.HistoricoVendaResponse;
import atelie_api.service.CompraService;

@RestController
public class CompraController {

    private final CompraService compraService;

    public CompraController(CompraService compraService) {
        this.compraService = compraService;
    }

    // =========================
    // REALIZAR COMPRA
    // =========================

    @PostMapping("/compras")
    @ResponseStatus(HttpStatus.CREATED)
    public CompraResponse comprar(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CompraRequest request
    ) {
        return compraService.comprar(jwt, request);
    }

    // =========================
    // HISTÓRICO DE COMPRAS
    // =========================

    @GetMapping("/minhas-compras")
    public List<HistoricoCompraResponse> listarMinhasCompras(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return compraService.listarMinhasCompras(jwt);
    }

    // =========================
    // DETALHES DA COMPRA
    // =========================

    @GetMapping("/minhas-compras/{id}")
    public HistoricoCompraResponse detalharMinhaCompra(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") Integer id
    ) {
        return compraService.detalharMinhaCompra(jwt, id);
    }

    // =========================
    // HISTÓRICO DE VENDAS
    // =========================

    @GetMapping("/minhas-vendas")
    public List<HistoricoVendaResponse> listarMinhasVendas(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return compraService.listarMinhasVendas(jwt);
    }

    // =========================
    // DETALHES DA VENDA
    // =========================

    @GetMapping("/minhas-vendas/{id}")
    public HistoricoVendaResponse detalharMinhaVenda(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") Integer id
    ) {
        return compraService.detalharMinhaVenda(jwt, id);
    }
}