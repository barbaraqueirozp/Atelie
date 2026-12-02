
package com.example.ateli;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.ateli.databinding.ItemObraBinding;

import java.util.ArrayList;
import java.util.List;

public class ObraAdapter extends RecyclerView.Adapter<ObraAdapter.ObraViewHolder> {

    public interface OnObraClickListener {
        void onObraClick(Obra obra);
    }

    private final List<Obra> obras = new ArrayList<>();
    private final OnObraClickListener listener;
    private final boolean larguraFixa;

    public ObraAdapter(
            List<Obra> obrasIniciais,
            boolean larguraFixa,
            OnObraClickListener listener
    ) {
        this.obras.addAll(obrasIniciais);
        this.larguraFixa = larguraFixa;
        this.listener = listener;
    }

    public void atualizarLista(List<Obra> novasObras) {

        obras.clear();
        obras.addAll(novasObras);

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ObraViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {

        ItemObraBinding binding = ItemObraBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );

        if (larguraFixa) {

            ViewGroup.LayoutParams params =
                    binding.getRoot().getLayoutParams();

            params.width = parent.getResources()
                    .getDimensionPixelSize(
                            R.dimen.largura_card_obra
                    );

            binding.getRoot().setLayoutParams(params);
        }

        return new ObraViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ObraViewHolder holder,
            int position
    ) {

        holder.bind(obras.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return obras.size();
    }

    static class ObraViewHolder extends RecyclerView.ViewHolder {

        private final ItemObraBinding binding;

        ObraViewHolder(ItemObraBinding binding) {

            super(binding.getRoot());

            this.binding = binding;
        }

        void bind(Obra obra, OnObraClickListener listener) {

            binding.txtTitulo.setText(obra.getTitulo());
            binding.txtArtista.setText(obra.getArtista());
            binding.txtPreco.setText(obra.getPrecoFormatado());

            binding.imgObra.setBackgroundResource(
                    obra.getFundoRes()
            );

            if (obra.getImagemUrl() != null) {

                Glide.with(binding.imgObra)
                        .load(obra.getImagemUrl())
                        .into(binding.imgObra);

            } else {

                Glide.with(binding.imgObra)
                        .clear(binding.imgObra);

                binding.imgObra.setImageDrawable(null);
            }

            binding.imgObra.setContentDescription(
                    "Obra " + obra.getTitulo()
            );

            // Configura o botão de favoritos
            configurarFavorito(obra);

            // Abre os detalhes da obra
            binding.getRoot().setOnClickListener(v -> {

                if (listener != null) {
                    listener.onObraClick(obra);
                }
            });
        }

        // =========================
        // FAVORITOS
        // =========================

        private void configurarFavorito(Obra obra) {

            atualizarCoracao(obra);

            binding.btnFavoritar.setOnClickListener(v -> {

                Context context = v.getContext();

                if (FavoritosEstado.estaProcessando(
                        context, obra.getId()
                )) {
                    return;
                }

                binding.btnFavoritar.setEnabled(false);

                RecyclerView.Adapter<?> adapter =
                        getBindingAdapter();

                FavoritosEstado.alternar(
                        context,
                        obra.getId(),
                        new FavoritosEstado.Resultado() {

                            @Override
                            public void sucesso() {

                                if (adapter != null) {
                                    adapter.notifyDataSetChanged();
                                }
                            }

                            @Override
                            public void erro(String mensagem) {

                                if (adapter != null) {
                                    adapter.notifyDataSetChanged();
                                }

                                Toast.makeText(
                                        context,
                                        mensagem,
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        });
            });
        }

        private void atualizarCoracao(Obra obra) {

            Context context =
                    binding.getRoot().getContext();

            boolean favorito = FavoritosEstado.ehFavorito(
                    context,
                    obra.getId()
            );

            binding.btnFavoritar.setImageResource(
                    favorito
                            ? R.drawable.ic_coracao_cheio
                            : R.drawable.ic_coracao_vazio
            );

            binding.btnFavoritar.setContentDescription(
                    favorito
                            ? "Remover dos favoritos"
                            : "Adicionar aos favoritos"
            );

            binding.btnFavoritar.setEnabled(
                    FavoritosEstado.estaCarregado(context)
                            && !FavoritosEstado.estaProcessando(
                            context,
                            obra.getId()
                    )
            );
        }
    }
}
