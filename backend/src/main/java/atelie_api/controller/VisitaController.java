package atelie_api.controller;

import atelie_api.service.NotificacaoService;
import org.springframework.transaction.annotation.Transactional;


import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import atelie_api.dto.AgendaResponse;
import atelie_api.dto.VisitaRequest;
import atelie_api.model.Atelie;
import atelie_api.repository.AtelieRepository;
import atelie_api.repository.UsuarioRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import atelie_api.dto.VisitaResponse;
import org.springframework.web.bind.annotation.PatchMapping;


@RestController
@RequestMapping("/usuarios/{idArtista}/atelie")
public class VisitaController {

    /** Antecedência mínima para marcar uma visita. */
    private static final int ANTECEDENCIA_HORAS = 2;
    /** Até quantos dias à frente dá para agendar. */
    private static final int LIMITE_DIAS = 90;

    private final AtelieRepository atelies;
    private final UsuarioRepository usuarios;
    private final JdbcTemplate jdbc;
    private final NotificacaoService notificacaoService;

    public VisitaController(AtelieRepository atelies, UsuarioRepository usuarios, JdbcTemplate jdbc,
            NotificacaoService notificacaoService) {
        this.atelies = atelies;
        this.usuarios = usuarios;
        this.jdbc = jdbc;
        this.notificacaoService = notificacaoService;
    }

    @GetMapping("/agenda")
    public AgendaResponse agenda(@PathVariable Integer idArtista,
                                 @RequestParam String inicio,
                                 @RequestParam(defaultValue = "31") int dias) {
        Atelie a = buscarAtelie(idArtista);
        LocalDate primeiro = lerData(inicio);
        dias = Math.max(1, Math.min(dias, 62));

        List<AgendaResponse.DiaLivre> livres = new ArrayList<>();
        if (a.isAceitaVisitas()) {
            Set<LocalDateTime> ocupados = horariosOcupados(a.getIdAtelie(),
                    primeiro.atStartOfDay(), primeiro.plusDays(dias).atStartOfDay());

            for (int i = 0; i < dias; i++) {
                LocalDate dia = primeiro.plusDays(i);
                List<String> horarios = new ArrayList<>();
                for (LocalDateTime horario : horariosDoDia(a, dia)) {
                    if (!ocupados.contains(horario)) {
                        horarios.add(String.format("%02d:00", horario.getHour()));
                    }
                }
                if (!horarios.isEmpty()) {
                    livres.add(new AgendaResponse.DiaLivre(dia.toString(), horarios));
                }
            }
        }
        return new AgendaResponse(a.getNome(), a.isAceitaVisitas(),
                hora(a.getHoraAbertura()), hora(a.getHoraFechamento()), livres);
    }

    @Transactional
    @PostMapping("/visitas")
@ResponseStatus(HttpStatus.CREATED)
public Map<String, Object> agendar(
        @PathVariable Integer idArtista,
        @RequestBody VisitaRequest req,
        @AuthenticationPrincipal Jwt jwt
) {

    // Verifica se existe autenticação
    if (jwt == null) {
        throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Autenticação necessária"
        );
    }

    // Obtém a identidade do visitante pelo JWT
    Integer idVisitante;

    try {
        idVisitante = Integer.valueOf(jwt.getSubject());
    } catch (NumberFormatException e) {
        throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Identidade inválida"
        );
    }

    // Impede agendamentos em nome de terceiros
    if (req.idVisitante() != null
            && !req.idVisitante().equals(idVisitante)) {

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Você não pode agendar visitas em nome de outro usuário"
        );
    }

    // Verifica se o visitante existe
    var visitante = usuarios.findById(idVisitante)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não encontrado"
            ));

    // Verifica se a conta está ativa
    if (!"ativo".equals(visitante.getStatus())) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Conta indisponível para agendamento"
        );
    }

    // Impede agendamento no próprio ateliê
    if (idVisitante.equals(idArtista)) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Você não pode agendar visita no seu próprio ateliê"
        );
    }

    Atelie a = buscarAtelie(idArtista);

if (!a.isAceitaVisitas()) {
    throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Este ateliê não está recebendo visitas"
    );
}

LocalDateTime quando;
        try {
            quando = LocalDateTime.parse(req.dataHora());
        } catch (DateTimeParseException | NullPointerException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Data e hora inválidas");
        }

        // O horário precisa existir na agenda (dia de atendimento, dentro do expediente, no futuro)
        if (!horariosDoDia(a, quando.toLocalDate()).contains(quando)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este horário não está disponível");
        }

        try {
            Integer idVisita = jdbc.queryForObject("""
                    INSERT INTO public.visita (id_atelie, id_visitante, data_hora)
                    VALUES (?, ?, ?)
                    RETURNING id_visita
                    """, Integer.class, a.getIdAtelie(), idVisitante, Timestamp.valueOf(quando));
            notificacaoService.criar(
                    idArtista,
                    "VISITA_SOLICITADA",
                    "Nova solicitação de visita",
                    visitante.getNomeCompleto()
                            + " solicitou uma visita ao seu ateliê.",
                    idVisita
            );

            return Map.of("idVisita", idVisita,
                    "dataHora", quando.toString(),
                    "status", "pendente");
        } catch (DuplicateKeyException e) {
            // Outra pessoa reservou este horário um instante antes
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este horário acabou de ser reservado. Escolha outro.");
        }
    }

    @GetMapping("/visitas")
public List<VisitaResponse> listarVisitasRecebidas(
        @PathVariable Integer idArtista,
        @AuthenticationPrincipal Jwt jwt
) {

    if (jwt == null) {
        throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Autenticação necessária"
        );
    }

    if (!idArtista.toString().equals(jwt.getSubject())) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Você não pode acessar visitas de outro artista"
        );
    }

    var artista = usuarios.findById(idArtista)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Artista não encontrado"
            ));

    if (!"ativo".equals(artista.getStatus())) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Conta indisponível"
        );
    }

    Atelie a = buscarAtelie(idArtista);

    return jdbc.query("""
            SELECT v.id_visita,
                   v.id_atelie,
                   v.id_visitante,
                   u.nome_completo AS nome_visitante,
                   v.data_hora,
                   v.status
            FROM public.visita v
            JOIN public.usuario u
                ON u.id_usuario = v.id_visitante
            WHERE v.id_atelie = ?
            ORDER BY
                CASE WHEN v.status = 'pendente'
                     THEN 0 ELSE 1 END,
                v.data_hora ASC
            """,
            (rs, n) -> new VisitaResponse(
                    rs.getInt("id_visita"),
                    rs.getInt("id_atelie"),
                    idArtista,
                    rs.getInt("id_visitante"),
                    rs.getString("nome_visitante"),
                    a.getNome(),
                    rs.getTimestamp("data_hora")
                            .toLocalDateTime().toString(),
                    rs.getString("status")
            ),
            a.getIdAtelie()
    );
}
    @Transactional
    @PatchMapping("/visitas/{idVisita}/status")
public Map<String, Object> alterarStatusVisita(
        @PathVariable Integer idArtista,
        @PathVariable Integer idVisita,
        @RequestBody Map<String, String> dados,
        @AuthenticationPrincipal Jwt jwt
) {

    if (jwt == null) {
        throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Autenticação necessária"
        );
    }

    if (!idArtista.toString().equals(jwt.getSubject())) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Você não pode gerenciar visitas de outro artista"
        );
    }

    var artista = usuarios.findById(idArtista)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Artista não encontrado"
            ));

    if (!"ativo".equals(artista.getStatus())) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Conta indisponível"
        );
    }

    String novoStatus = dados.get("status");

    if (!"confirmada".equals(novoStatus)
            && !"recusada".equals(novoStatus)) {

        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Status inválido"
        );
    }

    Atelie a = buscarAtelie(idArtista);

    int alteradas = jdbc.update("""
            UPDATE public.visita
            SET status = ?
            WHERE id_visita = ?
              AND id_atelie = ?
              AND status = 'pendente'
              AND data_hora > ?
            """,
            novoStatus,
            idVisita,
            a.getIdAtelie(),
            Timestamp.valueOf(LocalDateTime.now())
    );

    if (alteradas == 0) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Esta visita não pode mais ser alterada"
        );
    }

    Integer idVisitanteNotificacao = jdbc.queryForObject("""
            SELECT id_visitante
            FROM public.visita
            WHERE id_visita = ?
            """, Integer.class, idVisita);

    boolean confirmada = "confirmada".equals(novoStatus);

    notificacaoService.criar(
            idVisitanteNotificacao,
            confirmada ? "VISITA_CONFIRMADA" : "VISITA_RECUSADA",
            confirmada ? "Visita confirmada" : "Visita recusada",
            confirmada
                    ? "Sua visita ao ateliê " + a.getNome() + " foi confirmada!"
                    : "Sua solicitação de visita ao ateliê "
                        + a.getNome() + " foi recusada.",
            idVisita
    );

    return Map.of(
            "idVisita", idVisita,
            "status", novoStatus
    );
}

    // =========================
    // AUXILIARES
    // =========================

    /** Horários de início de visita num dia, já descontando dias fechados, passado e antecedência. */
    private List<LocalDateTime> horariosDoDia(Atelie a, LocalDate dia) {
        LocalDateTime agora = LocalDateTime.now();
        if (dia.isBefore(agora.toLocalDate()) || dia.isAfter(agora.toLocalDate().plusDays(LIMITE_DIAS))) {
            return List.of();
        }
        Set<Integer> diasAbertos = new HashSet<>();
        for (String d : a.getDiasAtendimento().split(",")) {
            if (!d.isBlank()) diasAbertos.add(Integer.parseInt(d.trim()));
        }
        if (!diasAbertos.contains(dia.getDayOfWeek().getValue())) {
            return List.of();
        }

        List<LocalDateTime> horarios = new ArrayList<>();

LocalDateTime abertura = dia.atTime(a.getHoraAbertura());
LocalDateTime fechamento = dia.atTime(a.getHoraFechamento());

LocalDateTime horario = abertura
        .withMinute(0)
        .withSecond(0)
        .withNano(0);

if (horario.isBefore(abertura)) {
    horario = horario.plusHours(1);
}

while (!horario.plusHours(1).isAfter(fechamento)) {

    if (!horario.isBefore(
            agora.plusHours(ANTECEDENCIA_HORAS))) {

        horarios.add(horario);
    }

    horario = horario.plusHours(1);
}

return horarios;
    }

    private Set<LocalDateTime> horariosOcupados(Integer idAtelie, LocalDateTime de, LocalDateTime ate) {
        return new HashSet<>(jdbc.query("""
                SELECT data_hora FROM public.visita
                WHERE id_atelie = ? AND data_hora >= ? AND data_hora < ?
                  AND status IN ('pendente', 'confirmada')
                """, (rs, n) -> rs.getTimestamp(1).toLocalDateTime(),
                idAtelie, Timestamp.valueOf(de), Timestamp.valueOf(ate)));
    }

    private Atelie buscarAtelie(Integer idArtista) {
        return atelies.findByIdUsuario(idArtista).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Este artista ainda não cadastrou o ateliê"));
    }

    private static LocalDate lerData(String texto) {
        try {
            return LocalDate.parse(texto);
        } catch (DateTimeParseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Data inválida: " + texto);
        }
    }

    private static String hora(LocalTime t) {
        return String.format("%02d:%02d", t.getHour(), t.getMinute());
    }
}
