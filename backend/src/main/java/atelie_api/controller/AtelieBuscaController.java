package atelie_api.controller;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import atelie_api.dto.AteliePublicoResponse;
import atelie_api.model.Atelie;
import atelie_api.repository.AtelieRepository;
import atelie_api.repository.UsuarioRepository;

@RestController
@RequestMapping("/atelies")
public class AtelieBuscaController {

    private final AtelieRepository atelies;
    private final UsuarioRepository usuarios;

    public AtelieBuscaController(
            AtelieRepository atelies,
            UsuarioRepository usuarios
    ) {
        this.atelies = atelies;
        this.usuarios = usuarios;
    }

    @GetMapping
    public List<AteliePublicoResponse> listar(
            @RequestParam(required = false) String cidade,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) String especialidade
    ) {

        List<Atelie> resultados = atelies.findAll();

        return resultados.stream()

                .filter(a -> corresponde(a.getCidade(), cidade))

                .filter(a -> corresponde(a.getEstado(), estado))

                .filter(a -> corresponde(
                        a.getEspecialidade(), especialidade
                ))

                .flatMap(a -> usuarios.findById(a.getIdUsuario())
                        .stream()
                        .map(u -> new AteliePublicoResponse(
                                a.getIdUsuario(),
                                u.getNomeCompleto(),
                                a.getNome(),
                                a.getEspecialidade(),
                                a.getCidade(),
                                a.getEstado(),
                                a.isAceitaVisitas()
                        ))
                )

                .toList();
    }

    private boolean corresponde(String valor, String filtro) {

        if (filtro == null || filtro.isBlank()) {
            return true;
        }

        return normalizar(valor).equals(normalizar(filtro));
    }

    private String normalizar(String texto) {

        if (texto == null) {
            return "";
        }

        return Normalizer.normalize(
                        texto, Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }
}