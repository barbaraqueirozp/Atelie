package com.example.ateli;

import androidx.annotation.DrawableRes;

import com.example.ateli.api.ApiClient;

import java.text.NumberFormat;
import java.util.Locale;

public class Obra {

    private int idObra;
    private int idVendedor;
    private String titulo;
    private String nomeVendedor;
    private String tecnica;
    private double preco;
    private String descricao;
    private String imagemCapa;
    private String cidade;
    private String estado;

    public int getId() {
        return idObra;
    }

    public int getIdVendedor() {
        return idVendedor;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getArtista() {
        return nomeVendedor;
    }

    public String getCategoria() {
        return tecnica;
    }

    public double getPreco() {
        return preco;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getCidade() {
        return cidade;
    }

    public String getEstado() {
        return estado;
    }

    public String getImagemUrl() {
        return ApiClient.urlCompleta(imagemCapa);
    }

    @DrawableRes
    public int getFundoRes() {
        return idObra % 2 == 0
                ? R.drawable.bg_imagem_obra_2
                : R.drawable.bg_imagem_obra_1;
    }

    public String getPrecoFormatado() {
        return NumberFormat.getCurrencyInstance(
                new Locale("pt", "BR")
        ).format(preco);
    }
}