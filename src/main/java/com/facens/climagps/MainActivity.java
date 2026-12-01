package com.facens.climagps;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Looper;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;


public class MainActivity extends AppCompatActivity {

    private static final int CODIGO_PERMISSAO_LOCALIZACAO = 100;

    private TextView txtLatitude;
    private TextView txtLongitude;
    private TextView txtTemperatura;
    private TextView txtSensacao;
    private TextView txtCondicao;
    private TextView txtVento;
    private EditText editObservacao;
    private CheckBox checkFavorito;

    private LocationManager gerenteLocalizacao;
    private LocationListener escutaLocalizacao;

    private Double latitude;
    private Double longitude;
    private Double temperatura;
    private Double sensacaoTermica;
    private String condicao;
    private Double velocidadeVento;
    private String dataHora;
    private boolean climaConsultado = false;
    private boolean buscandoClima = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        txtLatitude = findViewById(R.id.txtLatitude);
        txtLongitude = findViewById(R.id.txtLongitude);
        txtTemperatura = findViewById(R.id.txtTemperatura);
        txtSensacao = findViewById(R.id.txtSensacao);
        txtCondicao = findViewById(R.id.txtCondicao);
        txtVento = findViewById(R.id.txtVento);
        editObservacao = findViewById(R.id.editObservacao);
        checkFavorito = findViewById(R.id.checkFavorito);

        Button btnConsultar = findViewById(R.id.btnConsultar);
        Button btnSalvar = findViewById(R.id.btnSalvar);
        Button btnHistorico = findViewById(R.id.btnHistorico);

        gerenteLocalizacao = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        escutaLocalizacao = new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull Location location) {
                mostrarCoordenadas(location);
                if (temPermissaoLocalizacao()) {
                    gerenteLocalizacao.removeUpdates(this);
                }
            }
        };

        btnConsultar.setOnClickListener(v -> consultarClima());
        btnSalvar.setOnClickListener(v -> salvarConsulta());
        btnHistorico.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, HistoricoActivity.class)));

        pedirPermissaoLocalizacao();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (gerenteLocalizacao != null && escutaLocalizacao != null && temPermissaoLocalizacao()) {
            gerenteLocalizacao.removeUpdates(escutaLocalizacao);
        }
    }


    private void pedirPermissaoLocalizacao() {
        if (temPermissaoLocalizacao()) {
            obterLocalizacao();
            return;
        }
        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                CODIGO_PERMISSAO_LOCALIZACAO);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != CODIGO_PERMISSAO_LOCALIZACAO) {
            return;
        }
        if (temPermissaoLocalizacao()) {
            obterLocalizacao();
        } else {
            Toast.makeText(this, "Permissão de localização negada.", Toast.LENGTH_LONG).show();
        }
    }

    private boolean temPermissaoLocalizacao() {
        boolean fina = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean aproximada = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        return fina || aproximada;
    }

    // le a ultima posição do gps
    private void obterLocalizacao() {
        if (!temPermissaoLocalizacao() || gerenteLocalizacao == null) {
            Toast.makeText(this, "Localização indisponível.", Toast.LENGTH_LONG).show();
            return;
        }

        boolean gpsLigado = gerenteLocalizacao.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean redeLigada = gerenteLocalizacao.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        if (!gpsLigado && !redeLigada) {
            Toast.makeText(this, "Localização indisponível. Ative o GPS do celular.", Toast.LENGTH_LONG).show();
            return;
        }

        try {
            Location ultima = null;
            if (gpsLigado) {
                ultima = gerenteLocalizacao.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }
            if (ultima == null && redeLigada) {
                ultima = gerenteLocalizacao.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }
            if (ultima != null) {
                mostrarCoordenadas(ultima);
            }

            String provedor = gpsLigado ? LocationManager.GPS_PROVIDER : LocationManager.NETWORK_PROVIDER;
            gerenteLocalizacao.requestLocationUpdates(provedor, 1000, 0, escutaLocalizacao, Looper.getMainLooper());
        } catch (SecurityException e) {
            Toast.makeText(this, "Permissão de localização negada.", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Localização indisponível.", Toast.LENGTH_LONG).show();
        }
    }

    private void mostrarCoordenadas(Location location) {
        latitude = location.getLatitude();
        longitude = location.getLongitude();
        txtLatitude.setText("Latitude: " + formatarCoordenada(latitude));
        txtLongitude.setText("Longitude: " + formatarCoordenada(longitude));
    }

    private void consultarClima() {
        if (!temPermissaoLocalizacao()) {
            Toast.makeText(this, "Permissão de localização negada.", Toast.LENGTH_LONG).show();
            pedirPermissaoLocalizacao();
            return;
        }
        if (latitude == null || longitude == null) {
            Toast.makeText(this, "Localização indisponível.", Toast.LENGTH_LONG).show();
            obterLocalizacao();
            return;
        }
        if (!temInternet()) {
            Toast.makeText(this, "Falta de internet.", Toast.LENGTH_LONG).show();
            return;
        }
        if (buscandoClima) {
            return;
        }
        buscarClima();
    }

    private boolean temInternet() {
        ConnectivityManager gerente = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (gerente == null) {
            return false;
        }
        Network rede = gerente.getActiveNetwork();
        if (rede == null) {
            return false;
        }
        NetworkCapabilities recursos = gerente.getNetworkCapabilities(rede);
        return recursos != null && recursos.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }


    private void buscarClima() {
        buscandoClima = true;
        final double lat = latitude;
        final double lon = longitude;

        new Thread(() -> {
            HttpURLConnection conexao = null;
            try {
                String endereco = String.format(Locale.US,
                        "https://api.open-meteo.com/v1/forecast?latitude=%f&longitude=%f&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m&timezone=auto",
                        lat, lon);
                conexao = (HttpURLConnection) new URL(endereco).openConnection();
                conexao.setRequestMethod("GET");
                conexao.setConnectTimeout(15000);
                conexao.setReadTimeout(15000);

                if (conexao.getResponseCode() != HttpURLConnection.HTTP_OK) {
                    mostrarMensagem("Erro na API.");
                    return;
                }

                StringBuilder jsonTexto = new StringBuilder();
                try (BufferedReader leitor = new BufferedReader(
                        new InputStreamReader(conexao.getInputStream(), StandardCharsets.UTF_8))) {
                    String linha;
                    while ((linha = leitor.readLine()) != null) {
                        jsonTexto.append(linha);
                    }
                }

                JSONObject atual = new JSONObject(jsonTexto.toString()).getJSONObject("current");
                double temp = atual.getDouble("temperature_2m");
                double sensacao = atual.getDouble("apparent_temperature");
                int codigoClima = atual.getInt("weather_code");
                double vento = atual.getDouble("wind_speed_10m");
                String condicaoTexto = traduzirCondicao(codigoClima);
                String momento = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("pt-BR"))
                        .format(new Date());

                runOnUiThread(() -> {
                    temperatura = temp;
                    sensacaoTermica = sensacao;
                    condicao = condicaoTexto;
                    velocidadeVento = vento;
                    dataHora = momento;
                    climaConsultado = true;
                    txtTemperatura.setText("Temperatura: " + formatarNumero(temp) + " °C");
                    txtSensacao.setText("Sensação térmica: " + formatarNumero(sensacao) + " °C");
                    txtCondicao.setText("Condição: " + condicaoTexto);
                    txtVento.setText("Vento: " + formatarNumero(vento) + " km/h");
                });
            } catch (JSONException e) {
                mostrarMensagem("Erro na API.");
            } catch (IOException e) {
                mostrarMensagem("Falta de internet.");
            } catch (Exception e) {
                mostrarMensagem("Erro na API.");
            } finally {
                if (conexao != null) {
                    conexao.disconnect();
                }
                runOnUiThread(() -> buscandoClima = false);
            }
        }).start();
    }

    // Traduz o código metereologico da open meteo para portugues
    private String traduzirCondicao(int codigo) {
        switch (codigo) {
            case 0:
                return "Céu limpo";
            case 1:
                return "Quase limpo";
            case 2:
                return "Parcialmente nublado";
            case 3:
                return "Nublado";
            case 45:
            case 48:
                return "Nevoeiro";
            case 51:
            case 53:
            case 55:
                return "Garoa";
            case 56:
            case 57:
                return "Garoa congelante";
            case 61:
                return "Chuva fraca";
            case 63:
                return "Chuva moderada";
            case 65:
                return "Chuva forte";
            case 66:
            case 67:
                return "Chuva congelante";
            case 71:
                return "Neve fraca";
            case 73:
                return "Neve moderada";
            case 75:
                return "Neve forte";
            case 77:
                return "Grãos de neve";
            case 80:
                return "Pancadas de chuva fracas";
            case 81:
                return "Pancadas de chuva";
            case 82:
                return "Pancadas de chuva fortes";
            case 85:
            case 86:
                return "Pancadas de neve";
            case 95:
                return "Trovoada";
            case 96:
            case 99:
                return "Trovoada com granizo";
            default:
                return "Condição desconhecida";
        }
    }

    private void salvarConsulta() {
        if (!climaConsultado || temperatura == null || latitude == null || longitude == null) {
            Toast.makeText(this, "Consulte o clima antes de salvar.", Toast.LENGTH_LONG).show();
            return;
        }

        String observacao = editObservacao.getText().toString().trim();
        boolean favorito = checkFavorito.isChecked();
        FirebaseAuth auth = FirebaseAuth.getInstance();

        if (auth.getCurrentUser() != null) {
            gravarConsulta(auth.getCurrentUser().getUid(), observacao, favorito);
            return;
        }


        auth.signInAnonymously().addOnCompleteListener(this, tarefa -> {
            if (tarefa.isSuccessful() && auth.getCurrentUser() != null) {
                gravarConsulta(auth.getCurrentUser().getUid(), observacao, favorito);
            } else {
                Toast.makeText(this, "Erro ao salvar.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void gravarConsulta(String uid, String observacao, boolean favorito) {
        FirebaseFirestore banco = FirebaseFirestore.getInstance();
        DocumentReference referencia = banco.collection("consultas").document();

        Map<String, Object> dados = new HashMap<>();
        dados.put("id", referencia.getId());
        dados.put("dataHora", dataHora);
        dados.put("latitude", latitude);
        dados.put("longitude", longitude);
        dados.put("temperatura", temperatura);
        dados.put("sensacaoTermica", sensacaoTermica);
        dados.put("condicao", condicao);
        dados.put("vento", velocidadeVento);
        dados.put("observacao", observacao);
        dados.put("favorito", favorito);
        dados.put("uid", uid);

        referencia.set(dados)
                .addOnSuccessListener(vazio ->
                        Toast.makeText(this, "Consulta salva.", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(erro ->
                        Toast.makeText(this, "Erro ao salvar.", Toast.LENGTH_LONG).show());
    }

    private void mostrarMensagem(String texto) {
        runOnUiThread(() -> Toast.makeText(MainActivity.this, texto, Toast.LENGTH_LONG).show());
    }

    private String formatarNumero(double valor) {
        return String.format(Locale.US, "%.1f", valor);
    }

    private String formatarCoordenada(double valor) {
        return String.format(Locale.US, "%.6f", valor);
    }
}
