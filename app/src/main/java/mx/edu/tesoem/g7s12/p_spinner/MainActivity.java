package mx.edu.tesoem.g7s12.p_spinner;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.PopupWindow;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity
        implements AdapterView.OnItemSelectedListener {

    private static final String TAG = "Pokedex";

    // Vistas de activity_main.xml
    private View raiz;
    private MaterialToolbar barraSuperior;
    private TextInputLayout campoBusqueda;
    private TextInputEditText textoBusqueda;
    private Button botonBuscar;
    private Spinner spinnerGeneracion;
    private Spinner spinnerPokemon;
    private Button botonVerFicha;
    private LinearProgressIndicator indicadorCarga;
    private TextView textoEstado;
    private Button botonReintentar;

    // Datos: lista completa (en caché/red) y lista filtrada mostrada en el Spinner
    private final List<Pokemon> pokedexCompleta = new ArrayList<>();
    private final List<Pokemon> pokedexFiltrada = new ArrayList<>();
    private PokemonSpinnerAdapter adaptador;
    private WikiDexCliente wikidex;
    private PokedexCache cache;

    private PopupWindow fichaFlotante;
    private int solicitudActual = 0;

    private static final String[] GENERACIONES = {
            "Todas las generaciones (1–1025)",
            "1.ª Gen · Kanto (#0001–#0151)",
            "2.ª Gen · Johto (#0152–#0251)",
            "3.ª Gen · Hoenn (#0252–#0386)",
            "4.ª Gen · Sinnoh (#0387–#0493)",
            "5.ª Gen · Unova (#0494–#0649)",
            "6.ª Gen · Kalos (#0650–#0721)",
            "7.ª Gen · Alola (#0722–#0809)",
            "8.ª Gen · Galar/Hisui (#0810–#0905)",
            "9.ª Gen · Paldea (#0906–#1025)"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);

        wikidex = new WikiDexCliente();
        cache = new PokedexCache(this);
        enlazarVistas();

        int separacionLista =
                getResources().getDimensionPixelSize(R.dimen.separacion_lista_spinner);
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, insets) -> {
            int tipos = WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime();
            Insets barras = insets.getInsets(tipos);
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom);

            int barraNavegacion =
                    insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
            spinnerPokemon.setDropDownVerticalOffset(separacionLista + barraNavegacion);
            spinnerGeneracion.setDropDownVerticalOffset(separacionLista);
            return insets;
        });

        configurarBarraSuperior();
        configurarBuscador();
        configurarSpinners();
        configurarCarga();
        cargarPokedex(false); // false = intenta caché primero (Offline-first)
    }

    @Override
    protected void onDestroy() {
        cerrarFicha();
        wikidex.cerrar();
        super.onDestroy();
    }

    private void enlazarVistas() {
        raiz = findViewById(R.id.main);
        barraSuperior = findViewById(R.id.barraSuperior);
        campoBusqueda = findViewById(R.id.campoBusqueda);
        textoBusqueda = findViewById(R.id.textoBusqueda);
        botonBuscar = findViewById(R.id.botonBuscar);
        spinnerGeneracion = findViewById(R.id.spinnerGeneracion);
        spinnerPokemon = findViewById(R.id.spinnerPokemon);
        botonVerFicha = findViewById(R.id.botonVerFicha);
        indicadorCarga = findViewById(R.id.indicadorCarga);
        textoEstado = findViewById(R.id.textoEstado);
        botonReintentar = findViewById(R.id.botonReintentar);
    }

    // ==================== 1. BARRA SUPERIOR ====================
    private void configurarBarraSuperior() {
        barraSuperior.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.accion_recargar) {
                // true = fuerza descarga fresca desde WikiDex y actualiza caché
                cargarPokedex(true);
                return true;
            }
            return false;
        });
    }

    // ==================== 2. BUSCADOR ====================
    private void configurarBuscador() {
        botonBuscar.setOnClickListener(v -> buscarPokemon());

        textoBusqueda.setOnEditorActionListener((v, accion, evento) -> {
            if (accion == EditorInfo.IME_ACTION_SEARCH) {
                buscarPokemon();
                return true;
            }
            return false;
        });

        textoBusqueda.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int i, int c, int d) {}

            @Override
            public void onTextChanged(CharSequence s, int i, int a, int c) {
                campoBusqueda.setError(null);
                campoBusqueda.setHelperText(getString(R.string.ayuda_busqueda));
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void buscarPokemon() {
        Editable editable = textoBusqueda.getText();
        String escrito = editable != null ? editable.toString().trim() : "";
        String consulta = normalizar(escrito);
        if (consulta.isEmpty()) {
            campoBusqueda.setError(getString(R.string.error_busqueda_vacia));
            return;
        }

        List<Integer> coincidencias = new ArrayList<>();
        for (int i = 1; i < pokedexFiltrada.size(); i++) {
            if (coincide(pokedexFiltrada.get(i), consulta)) {
                coincidencias.add(i);
            }
        }

        if (coincidencias.isEmpty()) {
            campoBusqueda.setError(
                    getString(R.string.error_sin_coincidencias, escrito));
            return;
        }

        int indice = 0;
        int actual = spinnerPokemon.getSelectedItemPosition();
        for (int k = 0; k < coincidencias.size(); k++) {
            if (coincidencias.get(k) > actual) {
                indice = k;
                break;
            }
        }

        campoBusqueda.setError(null);
        campoBusqueda.setHelperText(getString(R.string.ayuda_coincidencia,
                indice + 1, coincidencias.size()));
        ocultarTeclado();
        seleccionarYMostrar(coincidencias.get(indice));
    }

    private static boolean coincide(Pokemon pokemon, String consulta) {
        if (consulta.matches("\\d+")) {
            String sinceros = consulta.replaceFirst("^0+(?!$)", "");
            return String.valueOf(pokemon.getNumero()).equals(sinceros);
        }
        return normalizar(pokemon.getNombre()).contains(consulta);
    }

    // ==================== 3. SPINNERS (GENERACIÓN Y POKÉMON) ====================
    private void configurarSpinners() {
        // Spinner de Generación (Mejora 2)
        ArrayAdapter<String> adaptadorGen = new ArrayAdapter<>(
                this, R.layout.item_spinner_seleccion, GENERACIONES);
        adaptadorGen.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerGeneracion.setAdapter(adaptadorGen);
        spinnerGeneracion.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (!pokedexCompleta.isEmpty()) {
                    aplicarFiltroGeneracion(pos);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Spinner principal de Pokémon
        pokedexFiltrada.add(Pokemon.marcador(getString(R.string.spinner_marcador)));
        adaptador = new PokemonSpinnerAdapter(this, pokedexFiltrada);
        spinnerPokemon.setAdapter(adaptador);
        spinnerPokemon.setOnItemSelectedListener(this);

        botonVerFicha.setOnClickListener(v -> {
            Pokemon elegido = (Pokemon) spinnerPokemon.getSelectedItem();
            if (elegido != null && !elegido.esMarcador()) {
                mostrarFicha(elegido);
            }
        });
    }

    private void aplicarFiltroGeneracion(int genIndex) {
        int min = 1, max = 9999;
        switch (genIndex) {
            case 1: min = 1; max = 151; break;
            case 2: min = 152; max = 251; break;
            case 3: min = 252; max = 386; break;
            case 4: min = 387; max = 493; break;
            case 5: min = 494; max = 649; break;
            case 6: min = 650; max = 721; break;
            case 7: min = 722; max = 809; break;
            case 8: min = 810; max = 905; break;
            case 9: min = 906; max = 1025; break;
        }

        Pokemon marcador = pokedexFiltrada.get(0);
        pokedexFiltrada.clear();
        pokedexFiltrada.add(marcador);

        for (Pokemon p : pokedexCompleta) {
            if (p.getNumero() >= min && p.getNumero() <= max) {
                pokedexFiltrada.add(p);
            }
        }

        adaptador.notifyDataSetChanged();
        spinnerPokemon.setSelection(0);
        botonVerFicha.setEnabled(false);
        campoBusqueda.setError(null);
        campoBusqueda.setHelperText(getString(R.string.ayuda_busqueda));

        int totalFiltrados = pokedexFiltrada.size() - 1;
        barraSuperior.setSubtitle(getResources().getQuantityString(
                R.plurals.subtitulo_total, totalFiltrados, totalFiltrados));
    }

    @Override
    public void onItemSelected(AdapterView<?> padre, View vista, int posicion, long id) {
        Pokemon pokemon = adaptador.getItem(posicion);
        boolean esPokemon = pokemon != null && !pokemon.esMarcador();
        botonVerFicha.setEnabled(esPokemon);
        if (esPokemon) {
            mostrarFicha(pokemon);
        }
    }

    @Override
    public void onNothingSelected(AdapterView<?> padre) {
        botonVerFicha.setEnabled(false);
    }

    private void seleccionarYMostrar(int posicion) {
        if (spinnerPokemon.getSelectedItemPosition() == posicion) {
            mostrarFicha(pokedexFiltrada.get(posicion));
        } else {
            spinnerPokemon.setSelection(posicion);
        }
    }

    // ==================== 4. CARGA Y CACHÉ OFFLINE ====================
    private void configurarCarga() {
        botonReintentar.setOnClickListener(v -> cargarPokedex(true));
    }

    private void cargarPokedex(boolean forzarRed) {
        cerrarFicha();

        // Mejora 3: Si no se fuerza descarga, intentamos cargar desde caché local primero
        if (!forzarRed) {
            PokedexCache.ResultadoCache enCache = cache.leer();
            if (enCache != null && !enCache.lista.isEmpty()) {
                poblarDatos(enCache.lista,
                        getString(R.string.estado_cache, enCache.lista.size(), enCache.fechaActualizacion));
                return;
            }
        }

        if (!hayConexion()) {
            mostrarError(getString(R.string.error_sin_conexion));
            return;
        }

        indicadorCarga.show();
        textoEstado.setText(R.string.estado_cargando);
        botonReintentar.setVisibility(View.GONE);
        spinnerGeneracion.setEnabled(false);
        spinnerPokemon.setEnabled(false);
        botonBuscar.setEnabled(false);

        wikidex.obtenerPokedex(new WikiDexCliente.Respuesta<List<Pokemon>>() {
            @Override
            public void exito(List<Pokemon> lista) {
                cache.guardar(lista);
                String ahora = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                        .format(new Date());
                poblarDatos(lista, getString(R.string.estado_listo, lista.size(), ahora));
            }

            @Override
            public void error(Exception causa) {
                mostrarError(getString(R.string.error_carga, causa.getMessage()));
            }
        });
    }

    private void poblarDatos(List<Pokemon> lista, String mensajeEstado) {
        pokedexCompleta.clear();
        pokedexCompleta.addAll(lista);

        spinnerGeneracion.setEnabled(true);
        spinnerPokemon.setEnabled(true);
        botonBuscar.setEnabled(true);
        indicadorCarga.hide();
        botonReintentar.setVisibility(View.GONE);
        textoEstado.setText(mensajeEstado);

        aplicarFiltroGeneracion(spinnerGeneracion.getSelectedItemPosition());
    }

    private void mostrarError(String mensaje) {
        indicadorCarga.hide();
        textoEstado.setText(mensaje);
        botonReintentar.setVisibility(View.VISIBLE);
    }

    // ==================== 5. FICHA FLOTANTE CON CHIPS M3 DINÁMICOS ====================
    private void mostrarFicha(Pokemon pokemon) {
        cerrarFicha();

        View contenido = getLayoutInflater().inflate(R.layout.popup_pokemon, null);
        TextView textoNumero = contenido.findViewById(R.id.textoNumero);
        TextView textoNombre = contenido.findViewById(R.id.textoNombre);
        Button botonCerrar = contenido.findViewById(R.id.botonCerrarFicha);

        textoNumero.setText(pokemon.getNumeroFormateado());
        textoNombre.setText(pokemon.getNombre());
        botonCerrar.setOnClickListener(v -> cerrarFicha());

        // Mejora 1: Chips de tipo estilizados con roles semánticos de Material 3
        ChipGroup grupoTipos = contenido.findViewById(R.id.grupoTipos);
        for (String tipo : pokemon.getTipos()) {
            Chip chip = new Chip(this);
            chip.setText(tipo);
            chip.setClickable(false);
            aplicarColorTipoM3(chip, tipo);
            grupoTipos.addView(chip);
        }

        int margen = getResources().getDimensionPixelSize(R.dimen.margen_ficha);
        int ancho = Math.min(
                getResources().getDisplayMetrics().widthPixels - 2 * margen,
                getResources().getDimensionPixelSize(R.dimen.ancho_maximo_ficha));

        PopupWindow ficha = new PopupWindow(contenido, ancho,
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        ficha.setOutsideTouchable(true);
        ficha.setBackgroundDrawable(
                AppCompatResources.getDrawable(this, R.drawable.bg_ficha_flotante));
        ficha.setElevation(getResources().getDimension(R.dimen.elevacion_ficha));
        ficha.setAnimationStyle(android.R.style.Animation_Dialog);
        ficha.setOnDismissListener(() -> {
            if (fichaFlotante == ficha) {
                fichaFlotante = null;
                solicitudActual++;
            }
        });

        fichaFlotante = ficha;
        ficha.showAtLocation(raiz, Gravity.CENTER, 0, 0);

        cargarDescripcion(pokemon, contenido);
    }

    /**
     * Asigna roles de contenedor de Material 3 según el tipo del Pokémon,
     * manteniendo compatibilidad automática con Modo Oscuro y Material You.
     */
    private void aplicarColorTipoM3(Chip chip, String tipo) {
        String norm = normalizar(tipo);
        int attrFondo;
        int attrTexto;

        if (norm.contains("fuego") || norm.contains("lucha") || norm.contains("dragon")) {
            attrFondo = com.google.android.material.R.attr.colorErrorContainer;
            attrTexto = com.google.android.material.R.attr.colorOnErrorContainer;
        } else if (norm.contains("agua") || norm.contains("hielo") || norm.contains("volador")) {
            attrFondo = com.google.android.material.R.attr.colorPrimaryContainer;
            attrTexto = com.google.android.material.R.attr.colorOnPrimaryContainer;
        } else if (norm.contains("planta") || norm.contains("bicho") || norm.contains("electrico") || norm.contains("hada")) {
            attrFondo = com.google.android.material.R.attr.colorTertiaryContainer;
            attrTexto = com.google.android.material.R.attr.colorOnTertiaryContainer;
        } else {
            attrFondo = com.google.android.material.R.attr.colorSecondaryContainer;
            attrTexto = com.google.android.material.R.attr.colorOnSecondaryContainer;
        }

        int colorFondo = MaterialColors.getColor(chip, attrFondo);
        int colorTexto = MaterialColors.getColor(chip, attrTexto);
        chip.setChipBackgroundColor(ColorStateList.valueOf(colorFondo));
        chip.setTextColor(colorTexto);
        chip.setChipStrokeWidth(0f);
    }

    private void cargarDescripcion(Pokemon pokemon, View contenido) {
        final int solicitud = ++solicitudActual;
        LinearProgressIndicator progreso = contenido.findViewById(R.id.progresoDetalle);
        TextView descripcion = contenido.findViewById(R.id.textoDescripcion);
        ImageView imagen = contenido.findViewById(R.id.imagenPokemon);
        Button botonWikidex = contenido.findViewById(R.id.botonAbrirWikidex);

        // 1. Revisar si la ficha ya está en caché local
        DetallePokemon enCache = cache.leerDetalle(pokemon.getNumero());
        if (enCache != null) {
            progreso.setVisibility(View.GONE);
            descripcion.setText(enCache.getDescripcion().isEmpty()
                    ? getString(R.string.ficha_sin_descripcion)
                    : enCache.getDescripcion());
            configurarAcciones(botonWikidex, enCache.getUrlPagina());
            Bitmap imgCache = cache.leerImagen(pokemon.getNumero());
            if (imgCache != null) {
                imagen.setPadding(0, 0, 0, 0);
                imagen.setImageBitmap(imgCache);
            } else if (enCache.getUrlImagen() != null && hayConexion()) {
                cargarImagen(pokemon, enCache.getUrlImagen(), imagen, solicitud);
            }
            return;
        }

        // 2. Si no está en caché, descargar de WikiDex y guardar
        wikidex.obtenerDetalle(pokemon.getNombre(),
                new WikiDexCliente.Respuesta<DetallePokemon>() {
                    @Override
                    public void exito(DetallePokemon detalle) {
                        cache.guardarDetalle(pokemon.getNumero(), detalle);
                        if (solicitud != solicitudActual) {
                            return;
                        }
                        progreso.setVisibility(View.GONE);
                        descripcion.setText(detalle.getDescripcion().isEmpty()
                                ? getString(R.string.ficha_sin_descripcion)
                                : detalle.getDescripcion());
                        configurarAcciones(botonWikidex, detalle.getUrlPagina());
                        if (detalle.getUrlImagen() != null) {
                            cargarImagen(pokemon, detalle.getUrlImagen(), imagen, solicitud);
                        }
                    }

                    @Override
                    public void error(Exception causa) {
                        if (solicitud == solicitudActual) {
                            progreso.setVisibility(View.GONE);
                            descripcion.setText(
                                    getString(R.string.ficha_error, causa.getMessage()));
                        }
                    }
                });
    }

    private void cargarImagen(Pokemon pokemon, String url, ImageView imagen, int solicitud) {
        wikidex.descargarImagen(url, new WikiDexCliente.Respuesta<Bitmap>() {
            @Override
            public void exito(Bitmap bitmap) {
                cache.guardarImagen(pokemon.getNumero(), bitmap);
                if (solicitud == solicitudActual) {
                    imagen.setPadding(0, 0, 0, 0);
                    imagen.setImageBitmap(bitmap);
                }
            }

            @Override
            public void error(Exception causa) {
                Log.w(TAG, "Sin imagen para " + pokemon.getNombre(), causa);
            }
        });
    }

    private void configurarAcciones(Button botonWikidex, String urlPagina) {
        botonWikidex.setEnabled(true);
        botonWikidex.setOnClickListener(v -> {
            cerrarFicha();
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(urlPagina)));
            } catch (ActivityNotFoundException sinNavegador) {
                Snackbar.make(raiz, R.string.error_sin_navegador,
                        Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void cerrarFicha() {
        if (fichaFlotante != null) {
            fichaFlotante.dismiss();
        }
    }

    // ==================== UTILIDADES ====================
    private static String normalizar(String texto) {
        String sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinAcentos.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
    }

    private boolean hayConexion() {
        ConnectivityManager red = getSystemService(ConnectivityManager.class);
        NetworkCapabilities capacidades =
                red.getNetworkCapabilities(red.getActiveNetwork());
        return capacidades != null && capacidades.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private void ocultarTeclado() {
        WindowCompat.getInsetsController(getWindow(), textoBusqueda)
                .hide(WindowInsetsCompat.Type.ime());
        textoBusqueda.clearFocus();
    }
}