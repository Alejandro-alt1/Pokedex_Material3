package mx.edu.tesoem.g7s12.p_spinner;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PokedexCache {

    private static final String ARCHIVO_CACHE = "pokedex_cache.json";
    private final File archivo;
    private final File dirFichas;

    public static class ResultadoCache {
        public final List<Pokemon> lista;
        public final String fechaActualizacion;

        public ResultadoCache(List<Pokemon> lista, String fechaActualizacion) {
            this.lista = lista;
            this.fechaActualizacion = fechaActualizacion;
        }
    }

    public PokedexCache(Context context) {
        this.archivo = new File(context.getCacheDir(), ARCHIVO_CACHE);
        this.dirFichas = new File(context.getCacheDir(), "fichas");
        if (!dirFichas.exists()) {
            dirFichas.mkdirs();
        }
    }

    public void guardar(List<Pokemon> lista) {
        try {
            JSONObject raiz = new JSONObject();
            String fecha = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                    .format(new Date());
            raiz.put("fecha", fecha);

            JSONArray array = new JSONArray();
            for (Pokemon p : lista) {
                if (p.esMarcador()) continue;
                JSONObject obj = new JSONObject();
                obj.put("numero", p.getNumero());
                obj.put("nombre", p.getNombre());
                JSONArray tiposJson = new JSONArray();
                for (String t : p.getTipos()) {
                    tiposJson.put(t);
                }
                obj.put("tipos", tiposJson);
                array.put(obj);
            }
            raiz.put("pokemon", array);

            try (FileOutputStream fos = new FileOutputStream(archivo)) {
                fos.write(raiz.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception ignored) {
        }
    }

    public ResultadoCache leer() {
        if (!archivo.exists()) return null;
        try (FileInputStream fis = new FileInputStream(archivo)) {
            byte[] datos = new byte[(int) archivo.length()];
            int leidos = fis.read(datos);
            if (leidos <= 0) return null;

            JSONObject raiz = new JSONObject(new String(datos, StandardCharsets.UTF_8));
            String fecha = raiz.optString("fecha", "Desconocida");
            JSONArray array = raiz.getJSONArray("pokemon");

            List<Pokemon> lista = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                int numero = obj.getInt("numero");
                String nombre = obj.getString("nombre");
                JSONArray tiposJson = obj.getJSONArray("tipos");
                List<String> tipos = new ArrayList<>();
                for (int j = 0; j < tiposJson.length(); j++) {
                    tipos.add(tiposJson.getString(j));
                }
                lista.add(new Pokemon(numero, nombre, tipos));
            }
            return lista.isEmpty() ? null : new ResultadoCache(lista, fecha);
        } catch (Exception e) {
            return null;
        }
    }

    public void guardarDetalle(int numero, DetallePokemon detalle) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("descripcion", detalle.getDescripcion());
            obj.put("urlPagina", detalle.getUrlPagina());
            obj.put("urlImagen", detalle.getUrlImagen() != null ? detalle.getUrlImagen() : "");
            File f = new File(dirFichas, numero + ".json");
            try (FileOutputStream fos = new FileOutputStream(f)) {
                fos.write(obj.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception ignored) {
        }
    }

    public DetallePokemon leerDetalle(int numero) {
        File f = new File(dirFichas, numero + ".json");
        if (!f.exists()) return null;
        try (FileInputStream fis = new FileInputStream(f)) {
            byte[] datos = new byte[(int) f.length()];
            if (fis.read(datos) <= 0) return null;
            JSONObject obj = new JSONObject(new String(datos, StandardCharsets.UTF_8));
            String urlImg = obj.optString("urlImagen", "");
            return new DetallePokemon(
                    "",
                    obj.optString("descripcion", ""),
                    urlImg.isEmpty() ? null : urlImg,
                    obj.optString("urlPagina", "")
            );
        } catch (Exception e) {
            return null;
        }
    }

    public void guardarImagen(int numero, Bitmap bitmap) {
        try {
            File f = new File(dirFichas, numero + ".png");
            try (FileOutputStream fos = new FileOutputStream(f)) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            }
        } catch (Exception ignored) {
        }
    }

    public Bitmap leerImagen(int numero) {
        File f = new File(dirFichas, numero + ".png");
        if (!f.exists()) return null;
        return BitmapFactory.decodeFile(f.getAbsolutePath());
    }
}