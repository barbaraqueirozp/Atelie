package com.example.ateli;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ateli.api.VisitaResponse;

import java.util.List;

public class VisitasActivity extends AppCompatActivity
        implements VisitaAdapter.AcoesVisita {

    private RecyclerView recyclerVisitas;
    private ProgressBar progresso;
    private TextView txtEstadoVazio;

    private LinearLayout grupoAbas;
    private Button btnRecebidas;
    private Button btnMinhasVisitas;

    private VisitaAdapter adapter;

    private int idUsuario;
    private boolean podeReceberVisitas;
    private boolean modoRecebidas;
    private boolean processandoAcao;

    private int versaoCarregamento = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!Sessao.possuiToken(this)
                || Sessao.idUsuario(this) <= 0) {

            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_visitas);

        idUsuario = Sessao.idUsuario(this);

        podeReceberVisitas = Sessao.ehVendedor(this)
                && Sessao.temAtelie(this);

        recyclerVisitas = findViewById(R.id.recyclerVisitas);
        progresso = findViewById(R.id.progressoVisitas);
        txtEstadoVazio = findViewById(R.id.txtEstadoVazio);

        grupoAbas = findViewById(R.id.grupoAbas);
        btnRecebidas = findViewById(R.id.btnRecebidas);
        btnMinhasVisitas = findViewById(R.id.btnMinhasVisitas);

        recyclerVisitas.setLayoutManager(
                new LinearLayoutManager(this)
        );

        findViewById(R.id.btnVoltar)
                .setOnClickListener(v -> finish());

        btnRecebidas.setOnClickListener(v ->
                selecionarAba(true));

        btnMinhasVisitas.setOnClickListener(v ->
                selecionarAba(false));

        grupoAbas.setVisibility(
                podeReceberVisitas ? View.VISIBLE : View.GONE
        );

        selecionarAba(podeReceberVisitas);
    }

    private void selecionarAba(boolean recebidas) {

        modoRecebidas = recebidas && podeReceberVisitas;

        atualizarCoresAbas();

        adapter = new VisitaAdapter(modoRecebidas, this);

        recyclerVisitas.setAdapter(adapter);

        carregarVisitas();
    }

    private void atualizarCoresAbas() {

        int selecionado = Color.parseColor("#594337");
        int naoSelecionado = Color.parseColor("#EBDDCB");
        int textoEscuro = Color.parseColor("#261B16");

        btnRecebidas.setBackgroundTintList(
                ColorStateList.valueOf(
                        modoRecebidas
                                ? selecionado : naoSelecionado
                )
        );

        btnRecebidas.setTextColor(
                modoRecebidas ? Color.WHITE : textoEscuro
        );

        btnMinhasVisitas.setBackgroundTintList(
                ColorStateList.valueOf(
                        modoRecebidas
                                ? naoSelecionado : selecionado
                )
        );

        btnMinhasVisitas.setTextColor(
                modoRecebidas ? textoEscuro : Color.WHITE
        );
    }

    private void carregarVisitas() {

        final int versao = ++versaoCarregamento;

        progresso.setVisibility(View.VISIBLE);
        txtEstadoVazio.setVisibility(View.GONE);
        recyclerVisitas.setVisibility(View.GONE);

        VisitaRepositorio.Resultado<List<VisitaResponse>>
                resultado = new VisitaRepositorio.Resultado<
                List<VisitaResponse>>() {

            @Override
            public void sucesso(List<VisitaResponse> dados) {

                if (isFinishing() || isDestroyed()
                        || versao != versaoCarregamento) {
                    return;
                }

                progresso.setVisibility(View.GONE);

                adapter.atualizarLista(dados);

                if (dados == null || dados.isEmpty()) {

                    txtEstadoVazio.setText(
                            modoRecebidas
                                    ? "Nenhuma visita recebida."
                                    : "Você ainda não possui visitas."
                    );

                    txtEstadoVazio.setVisibility(View.VISIBLE);

                } else {

                    recyclerVisitas.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void erro(String mensagem) {

                if (isFinishing() || isDestroyed()
                        || versao != versaoCarregamento) {
                    return;
                }

                progresso.setVisibility(View.GONE);

                txtEstadoVazio.setText(
                        mensagem + "\nToque aqui para tentar novamente."
                );

                txtEstadoVazio.setVisibility(View.VISIBLE);

                txtEstadoVazio.setOnClickListener(v ->
                        carregarVisitas());
            }
        };

        txtEstadoVazio.setOnClickListener(null);

        if (modoRecebidas) {

            VisitaRepositorio.listarRecebidas(
                    idUsuario, resultado
            );

        } else {

            VisitaRepositorio.listarMinhas(resultado);
        }
    }

    @Override
    public void confirmar(VisitaResponse visita) {

        new AlertDialog.Builder(this)
                .setTitle("Confirmar visita")
                .setMessage(
                        "Deseja confirmar esta solicitação de visita?"
                )
                .setNegativeButton("Voltar", null)
                .setPositiveButton("Confirmar", (dialog, which) ->
                        alterarStatus(visita, "confirmada"))
                .show();
    }

    @Override
    public void recusar(VisitaResponse visita) {

        new AlertDialog.Builder(this)
                .setTitle("Recusar visita")
                .setMessage(
                        "Ao recusar, o horário será liberado "
                                + "para outros agendamentos."
                )
                .setNegativeButton("Voltar", null)
                .setPositiveButton("Recusar", (dialog, which) ->
                        alterarStatus(visita, "recusada"))
                .show();
    }

    @Override
    public void cancelar(VisitaResponse visita) {

        new AlertDialog.Builder(this)
                .setTitle("Cancelar visita")
                .setMessage(
                        "Tem certeza de que deseja cancelar "
                                + "este agendamento?"
                )
                .setNegativeButton("Voltar", null)
                .setPositiveButton("Cancelar visita",
                        (dialog, which) -> {

                            if (processandoAcao) {
                                return;
                            }

                            processandoAcao = true;

                            VisitaRepositorio.cancelar(
                                    visita.getIdVisita(),
                                    resultadoAcao(
                                            "Visita cancelada com sucesso!"
                                    )
                            );
                        })
                .show();
    }

    private void alterarStatus(
            VisitaResponse visita,
            String status
    ) {

        if (processandoAcao) {
            return;
        }

        processandoAcao = true;

        String mensagem = status.equals("confirmada")
                ? "Visita confirmada com sucesso!"
                : "Visita recusada com sucesso!";

        VisitaRepositorio.alterarStatus(
                idUsuario,
                visita.getIdVisita(),
                status,
                resultadoAcao(mensagem)
        );
    }

    private VisitaRepositorio.Resultado<VisitaResponse>
    resultadoAcao(String mensagemSucesso) {

        return new VisitaRepositorio.Resultado<VisitaResponse>() {

            @Override
            public void sucesso(VisitaResponse dados) {

                processandoAcao = false;

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                Toast.makeText(
                        VisitasActivity.this,
                        mensagemSucesso,
                        Toast.LENGTH_SHORT
                ).show();

                carregarVisitas();
            }

            @Override
            public void erro(String mensagem) {

                processandoAcao = false;

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                Toast.makeText(
                        VisitasActivity.this,
                        mensagem,
                        Toast.LENGTH_LONG
                ).show();

                carregarVisitas();
            }
        };
    }
}