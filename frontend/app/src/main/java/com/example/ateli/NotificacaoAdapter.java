package com.example.ateli;

import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ateli.api.NotificacaoResponse;
import com.example.ateli.databinding.ItemNotificacaoBinding;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NotificacaoAdapter extends
        RecyclerView.Adapter<NotificacaoAdapter.ViewHolder> {

    private final List<NotificacaoResponse> notificacoes =
            new ArrayList<>();

    private final AoClicarNotificacao listener;

    public interface AoClicarNotificacao {
        void aoClicar(NotificacaoResponse notificacao);
    }

    public NotificacaoAdapter(AoClicarNotificacao listener) {
        this.listener = listener;
    }

    public void atualizarLista(
            List<NotificacaoResponse> novaLista) {

        notificacoes.clear();

        if (novaLista != null) {
            notificacoes.addAll(novaLista);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        ItemNotificacaoBinding binding =
                ItemNotificacaoBinding.inflate(
                        LayoutInflater.from(parent.getContext()),
                        parent,
                        false
                );

        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ViewHolder holder,
            int position) {

        NotificacaoResponse notificacao =
                notificacoes.get(position);

        ItemNotificacaoBinding binding = holder.binding;

        binding.txtTituloNotificacao.setText(
                notificacao.getTitulo()
        );

        binding.txtMensagemNotificacao.setText(
                notificacao.getMensagem()
        );

        binding.txtDataNotificacao.setText(
                formatarData(notificacao.getDataCriacao())
        );

        binding.imgIconeNotificacao.setImageResource(
                obterIcone(notificacao.getTipo())
        );

        // Diferencia notificações lidas e não lidas
        if (notificacao.isLida()) {

            binding.cardNotificacao.setCardBackgroundColor(
                    Color.parseColor("#FFFAF3")
            );

            binding.cardIcone.setCardBackgroundColor(
                    Color.parseColor("#F1E5D6")
            );

            binding.indicadorNaoLida.setVisibility(View.GONE);

            binding.txtTituloNotificacao.setTypeface(
                    Typeface.DEFAULT,
                    Typeface.NORMAL
            );

        } else {

            binding.cardNotificacao.setCardBackgroundColor(
                    Color.parseColor("#EEDDC8")
            );

            binding.cardIcone.setCardBackgroundColor(
                    Color.parseColor("#DBC4A8")
            );

            binding.indicadorNaoLida.setVisibility(View.VISIBLE);

            binding.txtTituloNotificacao.setTypeface(
                    Typeface.DEFAULT,
                    Typeface.BOLD
            );
        }

        binding.cardNotificacao.setOnClickListener(v -> {

            int posicao = holder.getBindingAdapterPosition();

            if (posicao != RecyclerView.NO_POSITION
                    && listener != null) {

                listener.aoClicar(
                        notificacoes.get(posicao)
                );
            }
        });
    }

    @Override
    public int getItemCount() {
        return notificacoes.size();
    }

    private int obterIcone(String tipo) {

        if (tipo == null) {
            return android.R.drawable.ic_dialog_info;
        }

        switch (tipo) {

            case "VISITA_SOLICITADA":
                return android.R.drawable.ic_menu_my_calendar;

            case "VISITA_CONFIRMADA":
                return android.R.drawable.checkbox_on_background;

            case "VISITA_RECUSADA":
            case "VISITA_CANCELADA":
                return android.R.drawable.ic_menu_close_clear_cancel;

            default:
                return android.R.drawable.ic_dialog_info;
        }
    }

    private String formatarData(String data) {

        if (data == null || data.isEmpty()) {
            return "";
        }

        try {

            Locale locale = new Locale("pt", "BR");

            SimpleDateFormat entrada =
                    new SimpleDateFormat(
                            "yyyy-MM-dd'T'HH:mm:ss",
                            locale
                    );

            SimpleDateFormat saida =
                    new SimpleDateFormat(
                            "dd/MM/yyyy 'às' HH:mm",
                            locale
                    );

            Date dataConvertida = entrada.parse(data);

            if (dataConvertida != null) {
                return saida.format(dataConvertida);
            }

        } catch (Exception ignorada) {
            // Mantém a data original se não conseguir formatar.
        }

        return data;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        final ItemNotificacaoBinding binding;

        ViewHolder(ItemNotificacaoBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
