package com.example.ateli;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.graphics.Color;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ateli.api.AteliePublicoResponse;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class AtelieAdapter extends
        RecyclerView.Adapter<AtelieAdapter.AtelieViewHolder> {

    private final List<AteliePublicoResponse> atelies =
            new ArrayList<>();

    private final OnArtistaClickListener listener;

    public interface OnArtistaClickListener {
        void onArtistaClick(AteliePublicoResponse atelie);
    }

    public AtelieAdapter(OnArtistaClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public AtelieViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_artista, parent, false);

        return new AtelieViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull AtelieViewHolder holder,
            int position
    ) {

        AteliePublicoResponse atelie = atelies.get(position);

        holder.txtNomeArtista.setText(atelie.getNomeArtista());

        holder.txtNomeAtelie.setText(atelie.getNomeAtelie());

        holder.txtEspecialidade.setText(atelie.getEspecialidade());

        if (atelie.isAceitaVisitas()) {

            holder.txtAceitaVisitas.setText("✓ Aceita visitas");

            holder.txtAceitaVisitas.setTextColor(
                    Color.parseColor("#527456")
            );

        } else {

            holder.txtAceitaVisitas.setText("Não recebe visitas");

            holder.txtAceitaVisitas.setTextColor(
                    Color.parseColor("#806C60")
            );
        }

        holder.btnVerPerfil.setOnClickListener(v -> {

            if (listener != null) {
                listener.onArtistaClick(atelie);
            }
        });

        holder.itemView.setOnClickListener(v -> {

            if (listener != null) {
                listener.onArtistaClick(atelie);
            }
        });
    }

    @Override
    public int getItemCount() {
        return atelies.size();
    }

    public void atualizarLista(
            List<AteliePublicoResponse> novaLista
    ) {

        atelies.clear();

        if (novaLista != null) {
            atelies.addAll(novaLista);
        }

        notifyDataSetChanged();
    }

    static class AtelieViewHolder extends RecyclerView.ViewHolder {

        TextView txtNomeArtista;
        TextView txtNomeAtelie;
        TextView txtEspecialidade;
        TextView txtAceitaVisitas;

        MaterialButton btnVerPerfil;

        public AtelieViewHolder(@NonNull View itemView) {

            super(itemView);

            txtNomeArtista = itemView.findViewById(
                    R.id.txtNomeArtista
            );

            txtNomeAtelie = itemView.findViewById(
                    R.id.txtNomeAtelie
            );

            txtEspecialidade = itemView.findViewById(
                    R.id.txtEspecialidadeArtista
            );

            txtAceitaVisitas = itemView.findViewById(
                    R.id.txtAceitaVisitas
            );

            btnVerPerfil = itemView.findViewById(
                    R.id.btnVerPerfilArtista
            );
        }
    }
}