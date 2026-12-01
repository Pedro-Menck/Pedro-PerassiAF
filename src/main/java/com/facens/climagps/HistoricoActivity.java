package com.facens.climagps;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

// lista filtro, ediçao da observaçao e exclusao
public class HistoricoActivity extends AppCompatActivity {

    private CheckBox checkSomenteFavoritos;
    private TextView txtVazio;
    private ListView listViewConsultas;

    private final List<ConsultaClimatica> listaCompleta = new ArrayList<>();
    private final List<ConsultaClimatica> listaExibida = new ArrayList<>();
    private ArrayAdapter<ConsultaClimatica> adapter;
    private boolean carregando = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_historico);
        setTitle("Histórico");

        checkSomenteFavoritos = findViewById(R.id.checkSomenteFavoritos);
        txtVazio = findViewById(R.id.txtVazio);
        listViewConsultas = findViewById(R.id.listViewConsultas);

        configurarLista();

        checkSomenteFavoritos.setOnCheckedChangeListener((botao, marcado) -> aplicarFiltro(true));

        listViewConsultas.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < listaExibida.size()) {
                abrirEdicao(listaExibida.get(position));
            }
        });

        listViewConsultas.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < listaExibida.size()) {
                confirmarExclusao(listaExibida.get(position));
            }
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        carregarConsultas();
    }

    private void configurarLista() {
        adapter = new ArrayAdapter<ConsultaClimatica>(this, R.layout.item_consulta, listaExibida) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View item = convertView != null
                        ? convertView
                        : getLayoutInflater().inflate(R.layout.item_consulta, parent, false);

                ConsultaClimatica consulta = getItem(position);
                if (consulta == null) {
                    return item;
                }

                TextView txtData = item.findViewById(R.id.txtItemData);
                TextView txtTemperatura = item.findViewById(R.id.txtItemTemperatura);
                TextView txtCondicao = item.findViewById(R.id.txtItemCondicao);
                TextView txtLocal = item.findViewById(R.id.txtItemLocal);
                TextView txtObservacao = item.findViewById(R.id.txtItemObservacao);
                TextView txtFavorito = item.findViewById(R.id.txtItemFavorito);

                txtData.setText(consulta.getDataHora());
                txtTemperatura.setText("Temperatura: " + formatarNumero(consulta.getTemperatura()) + " °C");
                txtCondicao.setText("Condição: " + consulta.getCondicao());
                txtLocal.setText("Lat: " + formatarCoordenada(consulta.getLatitude())
                        + "  Lon: " + formatarCoordenada(consulta.getLongitude()));

                String observacao = consulta.getObservacao();
                if (observacao == null || observacao.isEmpty()) {
                    txtObservacao.setText("Observação: —");
                } else {
                    txtObservacao.setText("Observação: " + observacao);
                }
                txtFavorito.setText(consulta.isFavorito() ? "Favorito: Sim" : "Favorito: Não");
                return item;
            }
        };
        listViewConsultas.setAdapter(adapter);
    }

    private void carregarConsultas() {
        if (carregando) {
            return;
        }
        carregando = true;

        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) {
            auth.signInAnonymously().addOnCompleteListener(this, tarefa -> {
                if (tarefa.isSuccessful() && auth.getCurrentUser() != null) {
                    buscarNoFirebase();
                } else {
                    carregando = false;
                    Toast.makeText(this, "Erro ao carregar o histórico.", Toast.LENGTH_LONG).show();
                }
            });
            return;
        }
        buscarNoFirebase();
    }

    private void buscarNoFirebase() {
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        FirebaseFirestore.getInstance()
                .collection("consultas")
                .whereEqualTo("uid", uid)
                .get()
                .addOnSuccessListener(resultado -> {
                    listaCompleta.clear();
                    for (DocumentSnapshot doc : resultado) {
                        listaCompleta.add(montarConsulta(doc));
                    }
                    ordenarPorData();
                    carregando = false;
                    aplicarFiltro(true);
                })
                .addOnFailureListener(erro -> {
                    carregando = false;
                    Toast.makeText(this, "Erro ao carregar o histórico", Toast.LENGTH_LONG).show();
                });
    }

    private ConsultaClimatica montarConsulta(DocumentSnapshot doc) {
        ConsultaClimatica consulta = new ConsultaClimatica();
        consulta.setId(doc.getId());
        consulta.setDataHora(doc.getString("dataHora") == null ? "" : doc.getString("dataHora"));
        consulta.setLatitude(valorNumero(doc.getDouble("latitude")));
        consulta.setLongitude(valorNumero(doc.getDouble("longitude")));
        consulta.setTemperatura(valorNumero(doc.getDouble("temperatura")));
        consulta.setSensacaoTermica(valorNumero(doc.getDouble("sensacaoTermica")));
        consulta.setCondicao(doc.getString("condicao") == null ? "" : doc.getString("condicao"));
        consulta.setVento(valorNumero(doc.getDouble("vento")));
        consulta.setObservacao(doc.getString("observacao") == null ? "" : doc.getString("observacao"));
        Boolean favorito = doc.getBoolean("favorito");
        consulta.setFavorito(favorito != null && favorito);
        return consulta;
    }

    private void ordenarPorData() {
        SimpleDateFormat formato = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("pt-BR"));
        Collections.sort(listaCompleta, (a, b) -> {
            try {
                Date dataA = formato.parse(a.getDataHora());
                Date dataB = formato.parse(b.getDataHora());
                if (dataA == null || dataB == null) {
                    return 0;
                }
                return dataB.compareTo(dataA);
            } catch (Exception e) {
                return 0;
            }
        });
    }

    private void aplicarFiltro(boolean avisar) {
        listaExibida.clear();
        boolean somenteFavoritos = checkSomenteFavoritos.isChecked();
        for (ConsultaClimatica consulta : listaCompleta) {
            if (!somenteFavoritos || consulta.isFavorito()) {
                listaExibida.add(consulta);
            }
        }
        adapter.notifyDataSetChanged();

        if (listaExibida.isEmpty()) {
            String mensagem = somenteFavoritos && !listaCompleta.isEmpty()
                    ? "Nenhuma consulta favorita."
                    : "Histórico vazio.";
            txtVazio.setText(mensagem);
            txtVazio.setVisibility(View.VISIBLE);
            if (avisar) {
                Toast.makeText(this, mensagem, Toast.LENGTH_SHORT).show();
            }
        } else {
            txtVazio.setVisibility(View.GONE);
        }
    }

    // mostra a consulta
    private void abrirEdicao(ConsultaClimatica consulta) {
        EditText campo = new EditText(this);
        campo.setText(consulta.getObservacao());
        campo.setHint("Observação (opcional)");
        campo.setFilters(new InputFilter[]{new InputFilter.LengthFilter(300)});

        int margem = (int) (16 * getResources().getDisplayMetrics().density);
        FrameLayout quadro = new FrameLayout(this);
        quadro.setPadding(margem, margem, margem, margem);
        quadro.addView(campo);

        String mensagem = "Data: " + consulta.getDataHora()
                + "\nTemperatura: " + formatarNumero(consulta.getTemperatura()) + " °C"
                + "\nSensação: " + formatarNumero(consulta.getSensacaoTermica()) + " °C"
                + "\nCondição: " + consulta.getCondicao()
                + "\nVento: " + formatarNumero(consulta.getVento()) + " km/h"
                + "\nLatitude: " + formatarCoordenada(consulta.getLatitude())
                + "\nLongitude: " + formatarCoordenada(consulta.getLongitude())
                + "\nFavorito: " + (consulta.isFavorito() ? "Sim" : "Não");

        new AlertDialog.Builder(this)
                .setTitle("Consulta")
                .setMessage(mensagem)
                .setView(quadro)
                .setPositiveButton("Salvar", (dialog, which) -> {
                    String novaObservacao = campo.getText().toString().trim();
                    FirebaseFirestore.getInstance()
                            .collection("consultas")
                            .document(consulta.getId())
                            .update("observacao", novaObservacao)
                            .addOnSuccessListener(vazio -> {
                                consulta.setObservacao(novaObservacao);
                                adapter.notifyDataSetChanged();
                                Toast.makeText(this, "Observação atualizada.", Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(erro ->
                                    Toast.makeText(this, "Erro ao editar.", Toast.LENGTH_LONG).show());
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }


    private void confirmarExclusao(ConsultaClimatica consulta) {
        new AlertDialog.Builder(this)
                .setTitle("Excluir")
                .setMessage("Deseja excluir esta consulta?")
                .setPositiveButton("Excluir", (dialog, which) -> {
                    FirebaseFirestore.getInstance()
                            .collection("consultas")
                            .document(consulta.getId())
                            .delete()
                            .addOnSuccessListener(vazio -> {
                                listaCompleta.remove(consulta);
                                aplicarFiltro(false);
                                Toast.makeText(this, "Consulta excluída.", Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(erro ->
                                    Toast.makeText(this, "Erro ao excluir.", Toast.LENGTH_LONG).show());
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private double valorNumero(Double valor) {
        return valor == null ? 0 : valor;
    }

    private String formatarNumero(double valor) {
        return String.format(Locale.US, "%.1f", valor);
    }

    private String formatarCoordenada(double valor) {
        return String.format(Locale.US, "%.6f", valor);
    }
}
