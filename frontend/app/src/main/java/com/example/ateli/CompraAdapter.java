package com.example.ateli;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.ateli.api.ApiClient;
import com.example.ateli.api.HistoricoCompraResponse;
import com.example.ateli.databinding.ItemCompraBinding;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CompraAdapter
        extends RecyclerView.Adapter<CompraAdapter.CompraViewHolder> {

    private final List<HistoricoCompraResponse> compras =
            new ArrayList<>();

    private final AoClicarCompra listener;

    private final NumberFormat formatoMoeda =
            NumberFormat.getCurrencyInstance(
                    new Locale("pt", "BR")
            );

    public interface AoClicarCompra {

        void aoClicar(HistoricoCompraResponse compra);
    }

    public CompraAdapter(AoClicarCompra listener) {
        this.listener = listener;
    }

    public void atualizarLista(
            List<HistoricoCompraResponse> novasCompras
    ) {

        compras.clear();

        if (novasCompras != null) {
            compras.addAll(novasCompras);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CompraViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {

        ItemCompraBinding binding =
                ItemCompraBinding.inflate(
                        LayoutInflater.from(parent.getContext()),
                        parent,
                        false
                );

        return new CompraViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(
            @NonNull CompraViewHolder holder,
            int position
    ) {

        HistoricoCompraResponse compra = compras.get(position);

        holder.binding.txtNumeroPedido.setText(
                "Pedido #" + compra.getIdTransacao()
        );

        holder.binding.txtDataCompra.setText(
                formatarData(compra.getDataTransacao())
        );

        holder.binding.txtTituloObra.setText(
                textoSeguro(
                        compra.getTituloObra(),
                        "Obra adquirida"
                )
        );

        holder.binding.txtNomeArtista.setText(
                textoSeguro(
                        compra.getNomeArtista(),
                        "Artista não informado"
                )
        );

        holder.binding.txtValorCompra.setText(
                formatarValor(compra.getValor())
        );

        holder.binding.txtStatusCompra.setText(
                formatarStatus(compra.getStatus())
        );

        holder.binding.txtTipoRecebimento.setText(
                formatarRecebimento(compra.getTipoRecebimento())
        );

        holder.binding.txtPagamentoSimulado.setVisibility(
                compra.isPagamentoSimulado()
                        ? View.VISIBLE
                        : View.GONE
        );

        // IMAGEM DA OBRA

        Glide.with(holder.itemView)
                .clear(holder.binding.imgObra);

        holder.binding.imgObra.setImageDrawable(null);

        holder.binding.imgObra.setContentDescription(
                "Imagem de " + textoSeguro(
                        compra.getTituloObra(),
                        "obra adquirida"
                )
        );

        String imagem = compra.getImagemCapa();

        if (imagem != null && !imagem.trim().isEmpty()) {

            Glide.with(holder.itemView)
                    .load(ApiClient.urlCompleta(imagem))
                    .centerCrop()
                    .into(holder.binding.imgObra);
        }

        // BOTÃO DE DETALHES

        holder.binding.btnVerDetalhes.setOnClickListener(v -> {

            if (listener != null) {
                listener.aoClicar(compra);
            }
        });
    }

    @Override
    public int getItemCount() {
        return compras.size();
    }

    @Override
    public void onViewRecycled(
            @NonNull CompraViewHolder holder
    ) {

        Glide.with(holder.itemView.getContext().getApplicationContext())
                .clear(holder.binding.imgObra);

        holder.binding.imgObra.setImageDrawable(null);

        holder.binding.btnVerDetalhes.setOnClickListener(null);

        super.onViewRecycled(holder);
    }

    // FORMATAÇÃO DOS VALORES

    private String formatarValor(BigDecimal valor) {

        if (valor == null) {
            return "Valor não informado";
        }

        return formatoMoeda.format(valor);
    }

    // FORMATAÇÃO DAS DATAS

    private String formatarData(String data) {

        if (data == null || data.trim().isEmpty()) {
            return "Data não informada";
        }

        try {

            LocalDateTime dataCompra =
                    LocalDateTime.parse(data);

            DateTimeFormatter formato =
                    DateTimeFormatter.ofPattern("dd/MM/yyyy");

            return dataCompra.format(formato);

        } catch (Exception e) {

            return "Data não informada";
        }
    }

    // FORMATAÇÃO DOS STATUS

    private String formatarStatus(String status) {

        if (status == null) {
            return "Status não informado";
        }

        switch (status.toLowerCase(Locale.ROOT)) {

            case "finalizada":
                return "Compra confirmada";

            case "aprovada":
                return "Pagamento aprovado";

            case "pendente":
                return "Compra pendente";

            case "cancelada":
                return "Compra cancelada";

            default:
                return "Status não informado";
        }
    }

    // FORMATAÇÃO DO RECEBIMENTO

    private String formatarRecebimento(String tipo) {

        if (tipo == null) {
            return "Recebimento não informado";
        }

        switch (tipo.toLowerCase(Locale.ROOT)) {

            case "entrega":
                return "Entrega pelos Correios";

            case "retirada":
                return "Retirada no ateliê";

            default:
                return "Recebimento não informado";
        }
    }

    private String textoSeguro(
            String texto,
            String alternativa
    ) {

        if (texto == null || texto.trim().isEmpty()) {
            return alternativa;
        }

        return texto;
    }

    static class CompraViewHolder
            extends RecyclerView.ViewHolder {

        final ItemCompraBinding binding;

        CompraViewHolder(ItemCompraBinding binding) {

            super(binding.getRoot());

            this.binding = binding;
        }
    }
}