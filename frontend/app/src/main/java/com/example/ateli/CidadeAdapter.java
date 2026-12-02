package com.example.ateli;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class CidadeAdapter extends
        RecyclerView.Adapter<CidadeAdapter.CidadeViewHolder> {

    private final List<String> cidades = new ArrayList<>();

    private String cidadeSelecionada;

    public CidadeAdapter(String cidadeSelecionada) {
        this.cidadeSelecionada = cidadeSelecionada;
    }

    @NonNull
    @Override
    public CidadeViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_cidade, parent, false);

        return new CidadeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull CidadeViewHolder holder, int position) {

        String cidade = cidades.get(position);

        String[] partes = cidade.split(", ", 2);

        holder.txtNomeCidade.setText(partes[0]);

        holder.txtEstadoCidade.setText(
                partes.length > 1 ? partes[1] : ""
        );

        holder.radioCidade.setChecked(
                cidade.equals(cidadeSelecionada)
        );

        holder.itemView.setSelected(
                cidade.equals(cidadeSelecionada)
        );

        holder.itemView.setOnClickListener(v -> {

            cidadeSelecionada = cidade;

            notifyDataSetChanged();
        });
    }

    @Override
    public int getItemCount() {
        return cidades.size();
    }

    public void atualizarLista(List<String> novaLista) {

        cidades.clear();
        cidades.addAll(novaLista);

        notifyDataSetChanged();
    }

    public String getCidadeSelecionada() {
        return cidadeSelecionada;
    }

    static class CidadeViewHolder extends RecyclerView.ViewHolder {

        TextView txtNomeCidade;
        TextView txtEstadoCidade;
        RadioButton radioCidade;

        public CidadeViewHolder(@NonNull View itemView) {

            super(itemView);

            txtNomeCidade = itemView.findViewById(
                    R.id.txtNomeCidade
            );

            txtEstadoCidade = itemView.findViewById(
                    R.id.txtEstadoCidade
            );

            radioCidade = itemView.findViewById(
                    R.id.radioCidade
            );
        }
    }
}