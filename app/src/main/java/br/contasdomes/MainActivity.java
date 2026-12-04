package br.contasdomes;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import java.util.ArrayList;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int VOZ = 1;
    private WebView web;
    private boolean pronto = false;
    private String pendente = null;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.addJavascriptInterface(new Ponte(), "Android");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                pronto = true;
                entregar();
            }
        });
        if (state == null && (getIntent().getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) == 0) {
            receberCompartilhado(getIntent());
        }
        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        receberCompartilhado(intent);
    }

    private void receberCompartilhado(Intent intent) {
        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            pendente = intent.getStringExtra(Intent.EXTRA_TEXT);
            entregar();
        }
    }

    private void entregar() {
        if (pronto && pendente != null) {
            web.evaluateJavascript("receber(" + JSONObject.quote(pendente) + ")", null);
            pendente = null;
        }
    }

    @Override
    protected void onActivityResult(int pedido, int resultado, Intent dados) {
        super.onActivityResult(pedido, resultado, dados);
        if (pedido == VOZ && resultado == RESULT_OK && dados != null) {
            ArrayList<String> textos = dados.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (textos != null && !textos.isEmpty()) {
                pendente = textos.get(0);
                entregar();
            }
        }
    }

    private class Ponte {
        @JavascriptInterface
        public void falar() {
            runOnUiThread(() -> {
                Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
                i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
                i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale o gasto. Ex.: posto 20 reais");
                try {
                    startActivityForResult(i, VOZ);
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(MainActivity.this, "Este celular não tem reconhecimento de voz.", Toast.LENGTH_LONG).show();
                }
            });
        }

        @JavascriptInterface
        public void compartilhar(String texto) {
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, texto);
                startActivity(Intent.createChooser(i, "Guardar cópia"));
            });
        }
    }
}
