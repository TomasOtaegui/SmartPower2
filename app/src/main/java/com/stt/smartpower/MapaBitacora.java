package com.stt.smartpower;

import android.annotation.SuppressLint;
import android.net.Uri;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.function.Consumer;

/** Mapa integrado. Solo los mosaicos visibles se descargan; Leaflet viaja con la app. */
final class MapaBitacora {
    private MapaBitacora() {}

    @SuppressLint("SetJavaScriptEnabled")
    static void configurar(WebView mapa, Runnable documentoListo, Consumer<Uri> abrirEnlace) {
        WebSettings settings = mapa.getSettings();
        // No se expone un puente JavaScript ni el sistema de archivos de la aplicación.
        settings.setJavaScriptEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setUserAgentString(settings.getUserAgentString() + " SmartPower/1.0 (com.stt.smartpower)");
        mapa.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (!"smartpower.local".equals(uri.getHost())) return null;
                String path = uri.getPath();
                if (!"/leaflet.js".equals(path) && !"/leaflet.css".equals(path)) {
                    return new WebResourceResponse("text/plain", "UTF-8", null);
                }
                try {
                    return new WebResourceResponse(path.endsWith(".js") ? "application/javascript" : "text/css",
                            "UTF-8", mapa.getContext().getAssets().open("mapa" + path));
                } catch (IOException e) { return new WebResourceResponse("text/plain", "UTF-8", null); }
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (request.isForMainFrame() && "https".equals(uri.getScheme())
                        && "www.openstreetmap.org".equals(uri.getHost())) abrirEnlace.accept(uri);
                return true;
            }
            @Override public void onPageFinished(WebView view, String url) { documentoListo.run(); }
        });
    }

    static void cargar(WebView mapa, RegistroBitacora registro) throws IOException {
        if (!registro.tieneUbicacion()) throw new IllegalArgumentException("Esta lectura no tiene ubicación");
        try (InputStream input = mapa.getContext().getAssets().open("mapa/mapa.html")) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] bytes = new byte[4096];
            int cantidad;
            while ((cantidad = input.read(bytes)) != -1) buffer.write(bytes, 0, cantidad);
            String html = new String(buffer.toByteArray(), StandardCharsets.UTF_8)
                    .replace("__LAT__", String.format(Locale.US, "%.8f", registro.latitud))
                    .replace("__LON__", String.format(Locale.US, "%.8f", registro.longitud));
            mapa.loadDataWithBaseURL("https://smartpower.local/", html, "text/html", "UTF-8", null);
        }
    }
}
