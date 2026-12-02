package com.example.ateli;

import android.content.Context;
import com.example.ateli.api.FavoritoResponse;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

// Estado compartilhado. Métodos e callbacks executados na thread principal.
public final class FavoritosEstado {
    private static final Set<Integer> ids = new HashSet<>();
    private static final Set<Integer> processando = new HashSet<>();
    private static final List<Resultado> aguardando = new ArrayList<>();
    private static String tokenAtual;
    private static boolean carregado;
    private static boolean carregando;
    private static long versao;

    public interface Resultado {
        void sucesso();
        void erro(String mensagem);
    }

    private FavoritosEstado() { }

    private static void verificarUsuario(Context context) {
        String token = Sessao.token(context);
        if (!Objects.equals(tokenAtual, token)) {
            tokenAtual = token;
            ids.clear();
            processando.clear();
            aguardando.clear();
            carregado = false;
            carregando = false;
            versao++;
        }
    }

    public static boolean ehFavorito(Context context, int idObra) {
        verificarUsuario(context);
        return ids.contains(idObra);
    }

    public static boolean estaCarregado(Context context) {
        verificarUsuario(context);
        return carregado;
    }

    public static boolean estaProcessando(Context context, int idObra) {
        verificarUsuario(context);
        return processando.contains(idObra);
    }

    public static void carregar(Context context, Resultado resultado) {
        Context app = context.getApplicationContext();
        verificarUsuario(app);
        if (tokenAtual == null || tokenAtual.trim().isEmpty()) {
            resultado.erro("Entre novamente na sua conta");
            return;
        }
        aguardando.add(resultado);
        carregado = false;
        iniciarConsulta(app);
    }

    private static void iniciarConsulta(Context app) {
        if (carregando || !processando.isEmpty() || aguardando.isEmpty()) return;
        carregando = true;
        final long requisicao = versao;
        FavoritoRepositorio.listar(new FavoritoRepositorio.Resultado<List<Obra>>() {
            @Override
            public void sucesso(List<Obra> obras) {
                verificarUsuario(app);
                if (requisicao != versao) return;
                ids.clear();
                for (Obra obra : obras) ids.add(obra.getId());
                concluirConsulta(app, requisicao, null);
            }

            @Override
            public void erro(String mensagem) {
                verificarUsuario(app);
                if (requisicao != versao) return;
                concluirConsulta(app, requisicao, mensagem);
            }
        });
    }

    private static void concluirConsulta(Context app, long requisicao, String erro) {
        carregando = false;
        carregado = erro == null;
        List<Resultado> callbacks = new ArrayList<>(aguardando);
        aguardando.clear();
        for (Resultado callback : callbacks) {
            verificarUsuario(app);
            if (requisicao != versao) return;
            if (erro == null) callback.sucesso();
            else callback.erro(erro);
        }
    }

    public static void alternar(Context context, int idObra, Resultado resultado) {
        Context app = context.getApplicationContext();
        verificarUsuario(app);
        if (!carregado || carregando || !aguardando.isEmpty()) {
            resultado.erro("Aguarde o carregamento dos favoritos");
            return;
        }
        if (processando.contains(idObra)) {
            resultado.erro("Esta obra já está sendo atualizada");
            return;
        }
        final long requisicao = versao;
        boolean adicionar = !ids.contains(idObra);
        processando.add(idObra);
        FavoritoRepositorio.Resultado<FavoritoResponse> callback =
                new FavoritoRepositorio.Resultado<FavoritoResponse>() {
                    @Override
                    public void sucesso(FavoritoResponse resposta) {
                        verificarUsuario(app);
                        if (requisicao != versao) return;
                        processando.remove(idObra);
                        if (resposta.isFavorito()) ids.add(idObra);
                        else ids.remove(idObra);
                        try {
                            resultado.sucesso();
                        } finally {
                            iniciarConsulta(app);
                        }
                    }

                    @Override
                    public void erro(String mensagem) {
                        verificarUsuario(app);
                        if (requisicao != versao) return;
                        processando.remove(idObra);
                        try {
                            resultado.erro(mensagem);
                        } finally {
                            iniciarConsulta(app);
                        }
                    }
                };
        if (adicionar) FavoritoRepositorio.adicionar(idObra, callback);
        else FavoritoRepositorio.remover(idObra, callback);
    }
}
