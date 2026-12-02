
package com.example.ateli;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.ateli.databinding.ItemMinhaObraBinding;

import java.util.ArrayList;
import java.util.List;

public class MinhasObrasAdapter extends
        RecyclerView.Adapter<MinhasObrasAdapter.ObraViewHolder> {

    private final List<Obra> obras = new ArrayList<>();
    private final AcoesObra listener;

    private boolean processando = false;

    public interface AcoesObra {

        void editar(Obra obra);

        void excluir(Obra obra);
    }

    public MinhasObrasAdapter(AcoesObra listener) {
        this.listener = listener;
    }

    public void atualizarLista(List<Obra> novasObras) {

        obras.clear();

        if (novasObras != null) {
            obras.addAll(novasObras);
        }

        notifyDataSetChanged();
    }

    public void setProcessando(boolean processando) {

        this.processando = processando;

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ObraViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {

        ItemMinhaObraBinding binding =
                ItemMinhaObraBinding.inflate(
                        LayoutInflater.from(parent.getContext()),
                        parent,
                        false
                );

        return new ObraViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ObraViewHolder holder,
            int position
    ) {

        holder.bind(
                obras.get(position),
                listener,
                processando
        );
    }

    @Override
    public int getItemCount() {
        return obras.size();
    }

    @Override
    public void onViewRecycled(
            @NonNull ObraViewHolder holder
    ) {

        Glide.with(
                holder.itemView.getContext()
                        .getApplicationContext()
        ).clear(holder.binding.imgObra);

        super.onViewRecycled(holder);
    }

    static class ObraViewHolder
            extends RecyclerView.ViewHolder {

        private final ItemMinhaObraBinding binding;

        ObraViewHolder(ItemMinhaObraBinding binding) {

            super(binding.getRoot());

            this.binding = binding;
        }

        void bind(
                Obra obra,
                AcoesObra listener,
                boolean processando
        ) {

            // INFORMAÇÕES DA OBRA

            binding.txtTitulo.setText(
                    obra.getTitulo()
            );

            binding.txtCategoria.setText(
                    obra.getCategoria()
            );

            binding.txtPreco.setText(
                    obra.getPrecoFormatado()
            );

            binding.txtStatus.setText(
                    obra.getStatusFormatado()
            );

            // IMAGEM DA OBRA

            binding.imgObra.setBackgroundResource(
                    obra.getFundoRes()
            );

            String imagemUrl = obra.getImagemUrl();

            Glide.with(binding.imgObra)
                    .clear(binding.imgObra);

            binding.imgObra.setImageDrawable(null);

            if (imagemUrl != null
                    && !imagemUrl.trim().isEmpty()) {

                Glide.with(binding.imgObra)
                        .load(imagemUrl)
                        .centerCrop()
                        .into(binding.imgObra);
            }

            binding.imgObra.setContentDescription(
                    "Obra " + obra.getTitulo()
            );

            // PERMISSÕES DE EDIÇÃO E EXCLUSÃO

            boolean podeEditar = obra.podeEditar();
            boolean podeExcluir = obra.podeExcluir();

            binding.grupoAcoes.setVisibility(
                    podeEditar || podeExcluir
                            ? View.VISIBLE
                            : View.GONE
            );

            binding.txtBloqueio.setVisibility(
                    podeEditar || podeExcluir
                            ? View.GONE
                            : View.VISIBLE
            );

            binding.btnEditar.setVisibility(
                    podeEditar
                            ? View.VISIBLE
                            : View.GONE
            );

            binding.btnExcluir.setVisibility(
                    podeExcluir
                            ? View.VISIBLE
                            : View.GONE
            );

            binding.btnEditar.setEnabled(
                    podeEditar && !processando
            );

            binding.btnExcluir.setEnabled(
                    podeExcluir && !processando
            );

            // BOTÃO EDITAR

            binding.btnEditar.setOnClickListener(v -> {

                if (listener != null
                        && podeEditar
                        && !processando) {

                    listener.editar(obra);
                }
            });

            // BOTÃO EXCLUIR

            binding.btnExcluir.setOnClickListener(v -> {

                if (listener != null
                        && podeExcluir
                        && !processando) {

                    listener.excluir(obra);
                }
            });
        }
    }
}
