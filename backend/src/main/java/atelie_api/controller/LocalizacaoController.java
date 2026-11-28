
package atelie_api.controller;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/localizacao")
public class LocalizacaoController {

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping("/cidade")
    public ResponseEntity<?> buscarCidade(
            @RequestParam double latitude,
            @RequestParam double longitude
    ) {
        if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                || latitude < -90 || latitude > 90
                || longitude < -180 || longitude > 180) {
            return ResponseEntity.badRequest()
                    .body(Map.of("erro", "Coordenadas inválidas"));
        }

        try {
            String url = "https://nominatim.openstreetmap.org/reverse"
                    + "?lat=" + URLEncoder.encode(
                            String.valueOf(latitude), StandardCharsets.UTF_8)
                    + "&lon=" + URLEncoder.encode(
                            String.valueOf(longitude), StandardCharsets.UTF_8)
                    + "&format=jsonv2&addressdetails=1";

            HttpRequest requisicao = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header(HttpHeaders.USER_AGENT,
                            "AtelieAcademico/1.0 (projeto educacional)")
                    .header(HttpHeaders.ACCEPT_LANGUAGE, "pt-BR")
                    .timeout(Duration.ofSeconds(15))
                    .GET()
                    .build();

            HttpResponse<String> resposta = httpClient.send(
                    requisicao,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (resposta.statusCode() != 200) {
                return ResponseEntity.status(502)
                        .body(Map.of("erro", "Serviço de mapas indisponível"));
            }

            JsonNode json = objectMapper.readTree(resposta.body());
            JsonNode endereco = json.path("address");

            String cidade = endereco.path("city").asText("");

            if (cidade.isBlank()) {
                cidade = endereco.path("town").asText("");
            }

            if (cidade.isBlank()) {
                cidade = endereco.path("village").asText("");
            }

            if (cidade.isBlank()) {
                cidade = endereco.path("municipality").asText("");
            }

            String estado = endereco.path("state").asText("");
            String codigoEstado = endereco.path("ISO3166-2-lvl4").asText("");

            if (codigoEstado.startsWith("BR-")) {
                codigoEstado = codigoEstado.substring(3);
            }

            if (cidade.isBlank()) {
                return ResponseEntity.status(404)
                        .body(Map.of("erro", "Cidade não encontrada"));
            }

            return ResponseEntity.ok(Map.of(
                    "cidade", cidade,
                    "estado", estado,
                    "uf", codigoEstado
            ));

        } catch (Exception e) {
            return ResponseEntity.status(502)
                    .body(Map.of("erro", "Falha ao consultar o serviço de mapas"));
        }
    }
}
