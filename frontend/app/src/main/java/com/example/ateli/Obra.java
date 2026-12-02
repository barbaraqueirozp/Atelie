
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

    // Novos campos para gerenciamento
    private String dimensoes;
    private String status;
    private String dataCadastro;
    private int visualizacoes;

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

    public String getDimensoes() {
        return dimensoes;
    }

    public String getStatus() {
        return status;
    }

    public String getDataCadastro() {
        return dataCadastro;
    }

    public int getVisualizacoes() {
        return visualizacoes;
    }

    public String getImagemUrl() {
        return ApiClient.urlCompleta(imagemCapa);
    }

    public boolean podeEditar() {
        return "disponivel".equals(status)
                || "em_analise".equals(status);
    }

    public boolean podeExcluir() {
        return podeEditar();
    }

    public String getStatusFormatado() {

        if (status == null) {
            return "Não informado";
        }

        switch (status) {

            case "disponivel":
                return "Disponível";

            case "vendida":
                return "Vendida";

            case "reservada":
                return "Reservada";

            case "em_analise":
                return "Em análise";

            case "excluida":
                return "Excluída";

            default:
                return "Não informado";
        }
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
