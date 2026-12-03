package atelie_api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import jakarta.servlet.DispatcherType;

@Configuration
public class SegurancaConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        http
            .csrf(AbstractHttpConfigurer::disable)

            .sessionManagement(session -> session
                .sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            .formLogin(AbstractHttpConfigurer::disable)

            .httpBasic(AbstractHttpConfigurer::disable)

            .authorizeHttpRequests(auth -> auth

                // Permite o processamento interno de erros

                .dispatcherTypeMatchers(
                    DispatcherType.ERROR
                ).permitAll()

                // ROTAS PUBLICAS

                .requestMatchers(
                    HttpMethod.POST,
                    "/login",
                    "/usuarios"
                ).permitAll()

                .requestMatchers(
                    HttpMethod.GET,
                    "/obras",
                    "/obras/{id}",
                    "/atelies",
                    "/uploads/**",
                    "/localizacao/cidade",
                    "/usuarios/{id}/atelie/agenda"
                ).permitAll()

                // ROTAS PRIVADAS

                .requestMatchers(
                    HttpMethod.GET,
                    "/usuarios/{id}/perfil",
                    "/usuarios/{id}/atelie",
                    "/usuarios/{id}/atelie/visitas",
                    "/minhas-visitas"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.PUT,
                    "/usuarios/{id}/atelie",
                    "/obras/{id}"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.DELETE,
                    "/obras/{id}"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.GET,
                    "/minhas-obras"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.POST,
                    "/obras",
                    "/usuarios/{id}/atelie/visitas"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.PATCH,
                    "/usuarios/{id}/atelie/visitas/{idVisita}/status",
                    "/minhas-visitas/{idVisita}/cancelar"
                ).authenticated()

                // SISTEMA DE FAVORITOS

                .requestMatchers(
                    HttpMethod.GET,
                    "/favoritos"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.PUT,
                    "/favoritos/{idObra}"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.DELETE,
                    "/favoritos/{idObra}"
                ).authenticated()

                // SISTEMA DE NOTIFICACOES

                .requestMatchers(
                    HttpMethod.GET,
                    "/notificacoes",
                    "/notificacoes/nao-lidas"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.PATCH,
                    "/notificacoes/lidas",
                    "/notificacoes/{id}/lida"
                ).authenticated()

                // SISTEMA DE COMPRAS

                .requestMatchers(
                    HttpMethod.POST,
                    "/compras"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.GET,
                    "/minhas-compras",
                    "/minhas-compras/{id}"
                ).authenticated()

                // SISTEMA DE VENDAS

                .requestMatchers(
                    HttpMethod.GET,
                    "/minhas-vendas",
                    "/minhas-vendas/{id}"
                ).authenticated()

                // SISTEMA DE CHAT

                .requestMatchers(
                    HttpMethod.GET,
                    "/chat/conversas",
                    "/chat/conversas/{id}/mensagens",
                    "/chat/nao-lidas"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.POST,
                    "/chat/conversas",
                    "/chat/conversas/{id}/mensagens"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.PATCH,
                    "/chat/conversas/{id}/lidas"
                ).authenticated()

                // CONFIGURACOES DA CONTA

                .requestMatchers(
                    HttpMethod.GET,
                    "/usuarios/{id}/configuracoes"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.PUT,
                    "/usuarios/{id}/configuracoes"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.PATCH,
                    "/usuarios/{id}/senha"
                ).authenticated()

                // Bloqueia todas as demais rotas

                .anyRequest().denyAll()
            )

            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(Customizer.withDefaults())
            );

        return http.build();
    }
}