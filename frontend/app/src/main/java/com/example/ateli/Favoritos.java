package com.example.ateli;
import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Set;
/** Favoritos guardados no celular (por usuário). */
public final class Favoritos {
    private Favoritos() { }
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("favoritos", Context.MODE_PRIVATE);
    }
    private static String chave(Context c) {
        return "ids_" + Sessao.idUsuario(c);
    }
    public static Set<String> ids(Context c) {
        return new HashSet<>(prefs(c).getStringSet(chave(c), new HashSet<>()));
    }
    public static boolean ehFavorito(Context c, int idObra) {
        return ids(c).contains(String.valueOf(idObra));
    }
    public static void alternar(Context c, int idObra) {
        Set<String> s = ids(c);
        String id = String.valueOf(idObra);
        if (!s.remove(id)) s.add(id);
        prefs(c).edit().putStringSet(chave(c), s).apply();
    }
    public static void remover(Context c, int idObra) {
        Set<String> s = ids(c);
        s.remove(String.valueOf(idObra));
        prefs(c).edit().putStringSet(chave(c), s).apply();
    }
}
