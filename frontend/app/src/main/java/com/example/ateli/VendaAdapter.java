package com.example.ateli;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.ateli.api.ApiClient;
import com.example.ateli.api.HistoricoVendaResponse;
import com.example.ateli.databinding.ItemVendaBinding;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class VendaAdapter
        extends RecyclerView.Adapter<VendaAdapter.VendaViewHolder> {

    private final List<HistoricoVendaResponse> vendas =
            new ArrayList<>();

    private final AoClicarVenda listener;

    private final Locale localeBrasil =
            new Locale("pt", "BR");

    public interface AoClicarVenda {

        void aoClicar(HistoricoVendaResponse venda);
    }

    public VendaAdapter(AoClicarVenda listener) {

        this.listener = listener;
    }

    public void atualizarLista(
            List<HistoricoVendaResponse> novaLista
    ) {

        vendas.clear();

        if (novaLista != null) {
            vendas.addAll(novaLista);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VendaViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {

        ItemVendaBinding binding =
                ItemVendaBinding.inflate(
                        LayoutInflater.from(parent.getContext()),
                        parent,
                        false
                );

        return new VendaViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(
            @NonNull VendaViewHolder holder,
            int position
    ) {

        HistoricoVendaResponse venda = vendas.get(position);

        // Número e data do pedido

        holder.binding.txtNumeroPedido.setText(
                "Pedido #" + venda.getIdTransacao()
        );

        holder.binding.txtDataVenda.setText(
                formatarData(venda.getDataTransacao())
        );

        // Status da venda

        holder.binding.txtStatusVenda.setText(
                formatarStatus(venda.getStatus())
        );

        // Informações da obra

        holder.binding.txtTituloObra.setText(
                textoSeguro(
                        venda.getTituloObra(),
                        "Obra sem título"
                )
        );

        holder.binding.txtNomeComprador.setText(
                "Comprador: " + textoSeguro(
                        venda.getNomeComprador(),
                        "Não informado"
                )
        );

        holder.binding.txtValorVenda.setText(
                formatarValor(venda.getValor())
        );

        // Modalidade de recebimento

        holder.binding.txtTipoRecebimento.setText(
                formatarRecebimento(
                        venda.getTipoRecebimento()
                )
        );

        // Pagamento simulado

        holder.binding.txtPagamentoSimulado.setVisibility(
                venda.isPagamentoSimulado()
                        ? View.VISIBLE
                        : View.GONE
        );

        // Imagem da obra

        Glide.with(holder.itemView)
                .clear(holder.binding.imgObra);

        holder.binding.imgObra.setImageDrawable(null);

        holder.binding.imgObra.setContentDescription(
                "Imagem da obra " + textoSeguro(
                        venda.getTituloObra(),
                        "sem título"
                )
        );

        String imagem = venda.getImagemCapa();

        if (imagem != null && !imagem.trim().isEmpty()) {

            Glide.with(holder.itemView)
                    .load(ApiClient.urlCompleta(imagem))
                    .centerCrop()
                    .into(holder.binding.imgObra);
        }

        // Botão de detalhes

        holder.binding.btnVerDetalhes.setOnClickListener(v -> {

            if (listener != null) {
                listener.aoClicar(venda);
            }
        });
    }

    @Override
    public int getItemCount() {

        return vendas.size();
    }

    // =========================
    // FORMATAÇÃO DOS DADOS
    // =========================

    private String formatarData(String data) {

        if (data == null || data.trim().isEmpty()) {
            return "Data não informada";
        }

        try {

            LocalDateTime dataHora =
                    LocalDateTime.parse(data);

            DateTimeFormatter formato =
                    DateTimeFormatter.ofPattern(
                            "dd/MM/yyyy",
                            localeBrasil
                    );

            return dataHora.format(formato);

        } catch (Exception e) {

            return "Data não informada";
        }
    }

    private String formatarValor(BigDecimal valor) {

        if (valor == null) {
            return "Valor não informado";
        }

        return NumberFormat
                .getCurrencyInstance(localeBrasil)
                .format(valor);
    }

    private String formatarStatus(String status) {

        if (status == null) {
            return "Status não informado";
        }

        switch (status.trim().toLowerCase(Locale.ROOT)) {

            case "finalizada":
                return "Venda confirmada";

            case "aprovada":
                return "Pagamento aprovado";

            case "pendente":
                return "Venda pendente";

            case "cancelada":
                return "Venda cancelada";

            default:
                return "Status não informado";
        }
    }

    private String formatarRecebimento(String tipo) {

        if (tipo == null) {
            return "Recebimento não informado";
        }

        switch (tipo.trim().toLowerCase(Locale.ROOT)) {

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

    // =========================
    // RECICLAGEM DOS CARDS
    // =========================

    @Override
    public void onViewRecycled(
            @NonNull VendaViewHolder holder
    ) {

        Glide.with(
                holder.itemView
                        .getContext()
                        .getApplicationContext()
        ).clear(holder.binding.imgObra);

        holder.binding.imgObra.setImageDrawable(null);

        holder.binding.btnVerDetalhes
                .setOnClickListener(null);

        super.onViewRecycled(holder);
    }

    static class VendaViewHolder
            extends RecyclerView.ViewHolder {

        final ItemVendaBinding binding;

        public VendaViewHolder(
                ItemVendaBinding binding
        ) {

            super(binding.getRoot());

            this.binding = binding;
        }
    }
}