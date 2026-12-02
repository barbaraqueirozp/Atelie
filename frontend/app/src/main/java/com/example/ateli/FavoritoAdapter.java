
package com.example.ateli;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.ateli.databinding.ItemFavoritoBinding;

import java.util.ArrayList;
import java.util.List;

public class FavoritoAdapter extends RecyclerView.Adapter<FavoritoAdapter.FavoritoViewHolder> {

    public interface OnRemoverListener {
        void onRemover(Obra obra);
    }

    private final List<Obra> obras = new ArrayList<>();
    private final OnRemoverListener listener;

    public FavoritoAdapter(
            List<Obra> obrasIniciais,
            OnRemoverListener listener
    ) {
        this.obras.addAll(obrasIniciais);
        this.listener = listener;
    }

    public void atualizarLista(List<Obra> novasObras) {

        obras.clear();
        obras.addAll(novasObras);

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public FavoritoViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {

        ItemFavoritoBinding binding =
                ItemFavoritoBinding.inflate(
                        LayoutInflater.from(parent.getContext()),
                        parent,
                        false
                );

        return new FavoritoViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(
            @NonNull FavoritoViewHolder holder,
            int position
    ) {
        holder.bind(obras.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return obras.size();
    }

    static class FavoritoViewHolder
            extends RecyclerView.ViewHolder {

        private final ItemFavoritoBinding binding;

        FavoritoViewHolder(ItemFavoritoBinding binding) {

            super(binding.getRoot());

            this.binding = binding;
        }

        void bind(Obra obra, OnRemoverListener listener) {

            binding.txtNomeObra.setText(obra.getTitulo());
            binding.txtArtista.setText(obra.getArtista());
            binding.txtPreco.setText(obra.getPrecoFormatado());

            if (obra.getImagemUrl() != null) {

                Glide.with(binding.imgObra)
                        .load(obra.getImagemUrl())
                        .into(binding.imgObra);

            } else {

                Glide.with(binding.imgObra)
                        .clear(binding.imgObra);

                binding.imgObra.setImageDrawable(null);
            }

            // Abre os detalhes ao clicar no card
            binding.getRoot().setOnClickListener(v -> {

                Intent intent = new Intent(
                        v.getContext(),
                        ObraDetalheActivity.class
                );

                intent.putExtra(
                        ObraDetalheActivity.EXTRA_OBRA_ID,
                        obra.getId()
                );

                v.getContext().startActivity(intent);
            });

            // Remove a obra dos favoritos
            binding.btnRemover.setOnClickListener(v -> {

                if (listener != null) {
                    listener.onRemover(obra);
                }
            });
        }
    }
}
