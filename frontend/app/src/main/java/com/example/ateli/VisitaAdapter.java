package com.example.ateli;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ateli.api.VisitaResponse;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import android.content.Intent;
import android.content.ActivityNotFoundException;
import android.net.Uri;
import android.widget.Toast;

public class VisitaAdapter extends
        RecyclerView.Adapter<VisitaAdapter.VisitaViewHolder> {

    private final List<VisitaResponse> visitas = new ArrayList<>();
    private final boolean modoArtista;
    private final AcoesVisita listener;

    public interface AcoesVisita {
        void confirmar(VisitaResponse visita);
        void recusar(VisitaResponse visita);
        void cancelar(VisitaResponse visita);
    }

    public VisitaAdapter(boolean modoArtista, AcoesVisita listener) {
        this.modoArtista = modoArtista;
        this.listener = listener;
    }

    public void atualizarLista(List<VisitaResponse> novaLista) {
        visitas.clear();

        if (novaLista != null) {
            visitas.addAll(novaLista);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VisitaViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_visita, parent, false);

        return new VisitaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull VisitaViewHolder holder, int position) {

        VisitaResponse visita = visitas.get(position);

        String status = visita.getStatus() == null
                ? "" : visita.getStatus();

        if (modoArtista) {
            holder.txtNome.setText(visita.getNomeVisitante());
            holder.txtAtelie.setText(visita.getNomeAtelie());
            holder.txtAtelie.setVisibility(View.VISIBLE);
        } else {
            holder.txtNome.setText(visita.getNomeAtelie());
            holder.txtAtelie.setVisibility(View.GONE);
        }

        boolean visitaFutura = false;

        try {
            LocalDateTime dataHora =
                    LocalDateTime.parse(visita.getDataHora());

            holder.txtData.setText("Data: " + dataHora.format(
                    DateTimeFormatter.ofPattern("dd/MM/yyyy")));

            holder.txtHora.setText("Horário: " + dataHora.format(
                    DateTimeFormatter.ofPattern("HH:mm")));

            visitaFutura = dataHora.isAfter(LocalDateTime.now());

        } catch (Exception e) {
            holder.txtData.setText("Data indisponível");
            holder.txtHora.setText("Horário indisponível");
        }

        switch (status) {
            case "pendente":
                holder.txtStatus.setText("Pendente");
                holder.txtStatus.setTextColor(
                        Color.parseColor("#946510"));
                break;

            case "confirmada":
                holder.txtStatus.setText("Confirmada");
                holder.txtStatus.setTextColor(
                        Color.parseColor("#39734D"));
                break;

            case "recusada":
                holder.txtStatus.setText("Recusada");
                holder.txtStatus.setTextColor(
                        Color.parseColor("#A15C50"));
                break;

            case "cancelada":
                holder.txtStatus.setText("Cancelada");
                holder.txtStatus.setTextColor(
                        Color.parseColor("#777777"));
                break;

            default:
                holder.txtStatus.setText(status);
                holder.txtStatus.setTextColor(
                        Color.parseColor("#777777"));
                break;
        }

        holder.grupoAcoesArtista.setVisibility(View.GONE);
        holder.btnCancelar.setVisibility(View.GONE);
        String endereco = visita.getEndereco();

        holder.grupoEndereco.setVisibility(View.GONE);
        holder.txtEndereco.setText("");
        holder.btnComoChegar.setOnClickListener(null);

        if (!modoArtista
                && status.equals("confirmada")
                && endereco != null
                && !endereco.trim().isEmpty()) {

            holder.grupoEndereco.setVisibility(View.VISIBLE);
            holder.txtEndereco.setText(endereco);

            holder.btnComoChegar.setOnClickListener(v -> {

                Uri uri = Uri.parse(
                        "geo:0,0?q=" + Uri.encode(endereco)
                );

                Intent intent = new Intent(
                        Intent.ACTION_VIEW, uri
                );

                try {
                    v.getContext().startActivity(intent);

                } catch (ActivityNotFoundException e) {

                    Toast.makeText(
                            v.getContext(),
                            "Nenhum aplicativo de mapas disponível",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            });
        }

        if (visitaFutura) {

            if (modoArtista && status.equals("pendente")) {
                holder.grupoAcoesArtista.setVisibility(View.VISIBLE);
            }

            if (!modoArtista &&
                    (status.equals("pendente") ||
                            status.equals("confirmada"))) {

                holder.btnCancelar.setVisibility(View.VISIBLE);
            }
        }

        holder.btnConfirmar.setOnClickListener(v ->
                listener.confirmar(visita));

        holder.btnRecusar.setOnClickListener(v ->
                listener.recusar(visita));

        holder.btnCancelar.setOnClickListener(v ->
                listener.cancelar(visita));
    }

    @Override
    public int getItemCount() {
        return visitas.size();
    }

    static class VisitaViewHolder extends RecyclerView.ViewHolder {

        TextView txtNome;
        TextView txtAtelie;
        TextView txtStatus;
        TextView txtData;
        TextView txtHora;

        LinearLayout grupoAcoesArtista;
        LinearLayout grupoEndereco;
        TextView txtEndereco;
        Button btnComoChegar;

        Button btnConfirmar;
        Button btnRecusar;
        Button btnCancelar;

        public VisitaViewHolder(@NonNull View itemView) {
            super(itemView);

            txtNome = itemView.findViewById(R.id.txtNomeVisita);
            txtAtelie = itemView.findViewById(R.id.txtNomeAtelie);
            txtStatus = itemView.findViewById(R.id.txtStatusVisita);
            txtData = itemView.findViewById(R.id.txtDataVisita);
            txtHora = itemView.findViewById(R.id.txtHoraVisita);

            grupoAcoesArtista =
                    itemView.findViewById(R.id.grupoAcoesArtista);

            btnConfirmar = itemView.findViewById(R.id.btnConfirmar);
            btnRecusar = itemView.findViewById(R.id.btnRecusar);
            btnCancelar = itemView.findViewById(R.id.btnCancelarVisita);
            grupoEndereco =
                    itemView.findViewById(R.id.grupoEndereco);

            txtEndereco =
                    itemView.findViewById(R.id.txtEnderecoVisita);

            btnComoChegar =
                    itemView.findViewById(R.id.btnComoChegar);
        }
    }
}