package org.iconnect.projection;

import android.Manifest;
import com.andrerinas.openheadunit.R;
import com.andrerinas.openheadunit.main.MainActivity;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbManager;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

public final class ConnectActivity extends Activity {
    private static final int MINT = 0xff8df3c7;
    private static final int GRAPHITE = 0xff13191d;
    private static final int MUTED = 0xffc5d0d3;
    private static final String[] MODES = {
        "CarPlay", "Android Auto", "HiCar", "CarLife", "Duplicación", "DLNA"
    };
    private boolean diagnostics;
    private AlertDialog projectionDialog;
    private String projectionMode;
    private final BroadcastReceiver usbChanges = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (projectionDialog != null) projectionDialog.setMessage(projectionStatus(projectionMode));
            if (diagnostics) showDiagnostics();
        }
    };

    @Override protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(UsbManager.ACTION_USB_DEVICE_ATTACHED);
        filter.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(usbChanges, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(usbChanges, filter);
        }
    }

    @Override protected void onStop() {
        unregisterReceiver(usbChanges);
        super.onStop();
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) diagnostics = state.getBoolean("diagnostics");
        render();
    }

    @Override protected void onResume() {
        super.onResume();
        immersive();
        if (diagnostics) render();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("diagnostics", diagnostics);
    }

    @SuppressWarnings("deprecation")
    private void immersive() {
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.systemBars());
                controller.setSystemBarsBehavior(
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    private void render() {
        if (diagnostics) showDiagnostics();
        else showConnect();
    }

    private void showConnect() {
        FrameLayout surface = new FrameLayout(this);
        surface.setBackgroundColor(GRAPHITE);
        FrameLayout artwork = new FrameLayout(this);
        ImageView image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.FIT_XY);
        image.setImageResource(R.drawable.iconnect_menu);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        artwork.addView(image, new FrameLayout.LayoutParams(-1, -1));
        surface.addView(artwork, new FrameLayout.LayoutParams(1, 1, Gravity.CENTER));
        surface.addOnLayoutChangeListener((view, left, top, right, bottom, a, b, c, d) -> {
            int width = right - left;
            int height = bottom - top;
            int fitWidth = Math.min(width, Math.round(height * 1672f / 941f));
            int fitHeight = Math.round(fitWidth * 941f / 1672f);
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) artwork.getLayoutParams();
            if (params.width != fitWidth || params.height != fitHeight) {
                params.width = fitWidth;
                params.height = fitHeight;
                artwork.setLayoutParams(params);
            }
        });
        addClock(artwork);
        addHotspot(artwork, "Diagnóstico", 855, 12, 1240, 99, this::openDiagnostics);
        addHotspot(artwork, "Buscar dispositivo", 82, 756, 782, 877, this::scan);
        for (int i = 0; i < MODES.length; i++) {
            int x = i % 2 == 0 ? 857 : 1257;
            int y = 149 + i / 2 * 245;
            String mode = MODES[i];
            addHotspot(artwork, mode, x, y, x + 383, y + 230, () -> openMode(mode));
        }
        setContentView(surface);
    }

    private void addClock(FrameLayout layer) {
        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("h:mm a");
        clock.setFormat24Hour("HH:mm");
        clock.setTextColor(Color.WHITE);
        clock.setGravity(Gravity.CENTER);
        clock.setBackgroundColor(0xff1c2226);
        layer.addView(clock, new FrameLayout.LayoutParams(1, 1, Gravity.TOP | Gravity.LEFT));
        layer.addOnLayoutChangeListener((view, left, top, right, bottom, a, b, c, d) -> {
            float scaleX = (right - left) / 1672f;
            float scaleY = (bottom - top) / 941f;
            int width = Math.round(157 * scaleX);
            int height = Math.round(66 * scaleY);
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) clock.getLayoutParams();
            if (params.width != width || params.height != height) {
                params.width = width;
                params.height = height;
                params.leftMargin = Math.round(1515 * scaleX);
                params.topMargin = Math.round(15 * scaleY);
                clock.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, 31 * scaleY);
                clock.setLayoutParams(params);
            }
        });
    }
 
    private void addHotspot(FrameLayout layer, String description, int left, int top,
                            int right, int bottom, Runnable action) {
        Button button = new Button(this);
        button.setContentDescription(description);
        button.setBackgroundTintList(new ColorStateList(
            new int[][]{new int[]{android.R.attr.state_pressed}, new int[]{android.R.attr.state_focused}, new int[]{}},
            new int[]{0x338df3c7, 0x338df3c7, Color.TRANSPARENT}));
        button.setMinWidth(0);
        button.setMinHeight(0);
        button.setOnClickListener(view -> action.run());
        layer.addView(button, new FrameLayout.LayoutParams(1, 1));
        layer.addOnLayoutChangeListener((view, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            float scaleX = (r - l) / 1672f;
            float scaleY = (b - t) / 941f;
            FrameLayout.LayoutParams bounds = (FrameLayout.LayoutParams) button.getLayoutParams();
            int width = Math.round((right - left) * scaleX);
            int height = Math.round((bottom - top) * scaleY);
            if (bounds.width != width || bounds.height != height) {
                bounds.width = width;
                bounds.height = height;
                bounds.leftMargin = Math.round(left * scaleX);
                bounds.topMargin = Math.round(top * scaleY);
                button.setLayoutParams(bounds);
            }
        });
    }

    private void openDiagnostics() {
        diagnostics = true;
        showDiagnostics();
    }

    private void scan() {
        openDiagnostics();
    }

    private void showDiagnostics() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(GRAPHITE);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(10), dp(24), dp(16));
        scroll.addView(content);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView brand = new ImageView(this);
        brand.setImageResource(R.drawable.iconnect_glass);
        brand.setContentDescription("IConnect");
        header.addView(brand, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView title = label("IConnect", 20, Color.WHITE);
        title.setPadding(dp(12), 0, dp(20), 0);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        header.addView(button("Conectar", () -> { diagnostics = false; render(); }));
        content.addView(header);
        TextView heading = label("Diagnóstico de conexión", 27, Color.WHITE);
        heading.setTypeface(null, Typeface.BOLD);
        content.addView(heading);

        String[] states = connectionStates();
        addStatus(content, "USB", states[0]);
        addStatus(content, "Bluetooth", states[1]);
        addStatus(content, "Wi-Fi", states[2]);

        LinearLayout actions = new LinearLayout(this);
        actions.addView(button("Actualizar", this::requestBluetooth));
        actions.addView(button("Copiar informe", () -> copyReport(states)));
        content.addView(actions);
        setContentView(scroll);
    }

    private String[] connectionStates() {
        UsbManager usb = getSystemService(UsbManager.class);
        int usbCount = usb == null ? 0 : usb.getDeviceList().size();
        String usbState = usbCount == 0 ? "Sin dispositivo USB visible" : usbCount + " dispositivo(s) USB visible(s)";

        BluetoothManager bt = getSystemService(BluetoothManager.class);
        BluetoothAdapter adapter = bt == null ? null : bt.getAdapter();
        String bluetooth = "No disponible";
        if (adapter != null) {
            if (Build.VERSION.SDK_INT >= 31
                && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                bluetooth = "Permiso de dispositivos cercanos pendiente";
            } else {
                try {
                    bluetooth = adapter.isEnabled() ? "Activado · " + adapter.getBondedDevices().size()
                        + " vinculado(s)" : "Desactivado";
                } catch (SecurityException error) {
                    bluetooth = "Estado no accesible";
                }
            }
        }
        ConnectivityManager network = getSystemService(ConnectivityManager.class);
        NetworkCapabilities capabilities = network == null ? null
            : network.getNetworkCapabilities(network.getActiveNetwork());
        WifiManager radio = getApplicationContext().getSystemService(WifiManager.class);
        String wifi = "Estado de Wi-Fi no disponible";
        if (radio != null) {
            wifi = radio.isWifiEnabled() ? "Activado · sin Wi-Fi en la conexión activa" : "Desactivado";
        }
        if (capabilities != null && capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            wifi = "Red Wi-Fi activa";
        }
        return new String[]{usbState, bluetooth, wifi};
    }

    private void requestBluetooth() {
        if (Build.VERSION.SDK_INT >= 31
            && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, 1);
        } else {
            refreshVisibleConnections();
        }
    }

    @Override public void onRequestPermissionsResult(int request, String[] names, int[] grants) {
        super.onRequestPermissionsResult(request, names, grants);
        if (request == 1) refreshVisibleConnections();
    }

    private void refreshVisibleConnections() {
        if (projectionDialog != null) projectionDialog.setMessage(projectionStatus(projectionMode));
        if (diagnostics) showDiagnostics();
    }

    private void copyReport(String[] states) {
        ClipboardManager clipboard = getSystemService(ClipboardManager.class);
        clipboard.setPrimaryClip(ClipData.newPlainText("Diagnóstico IConnect",
            "IConnect 0.5 · " + Build.MANUFACTURER + " " + Build.MODEL + " · Android "
                + Build.VERSION.RELEASE + "\nUSB: " + states[0] + "\nBluetooth: " + states[1]
                + "\nWi-Fi: " + states[2] + "\nSesión de proyección: sin iniciar"));
        Toast.makeText(this, "Informe copiado", Toast.LENGTH_SHORT).show();
    }

    private void openMode(String mode) {
        if ("CarPlay".equals(mode) || "Android Auto".equals(mode)) {
            openProjection(mode);
            return;
        }
        if ("DLNA".equals(mode)) {
            new AlertDialog.Builder(this).setTitle("DLNA y medios")
                .setItems(new String[]{"Buscar dispositivos DLNA", "Abrir archivo", "Abrir URL HTTPS"},
                    (dialog, choice) -> {
                        if (choice == 0) discoverDlna();
                        if (choice == 1) chooseMedia();
                        if (choice == 2) openMediaUrl();
                    })
                .setNegativeButton("Cerrar", null).show();
            return;
        }
        if ("Duplicación".equals(mode)) {
            new AlertDialog.Builder(this).setTitle("Duplicación")
                .setMessage("Comprueba si tu central ofrece una opción de pantalla inalámbrica. La captura y recepción de pantalla dentro de IConnect siguen pendientes.")
                .setPositiveButton("Pantalla inalámbrica", (dialog, choice) ->
                    openSystemSettings(Settings.ACTION_CAST_SETTINGS))
                .setNegativeButton("Cerrar", null).show();
            return;
        }
        String state = "Este modo todavía no tiene un receptor implementado en IConnect.";
        new AlertDialog.Builder(this).setTitle(mode).setMessage(state)
            .setPositiveButton("Diagnóstico", (dialog, choice) -> openDiagnostics())
            .setNegativeButton("Cerrar", null).show();
    }

    private void openProjection(String mode) {
        projectionMode = mode;
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(mode)
            .setMessage(projectionStatus(mode))
            .setNeutralButton("Comprobar", null)
            .setPositiveButton("Abrir receptor", (window, choice) -> {
                Intent receiver = new Intent(this, MainActivity.class);
                com.andrerinas.openheadunit.utils.Settings receiverSettings =
                    new com.andrerinas.openheadunit.utils.Settings(this);
                receiverSettings.setProjectionPlatform("CarPlay".equals(mode)
                    ? com.andrerinas.openheadunit.utils.Settings.ProjectionPlatform.CARPLAY
                    : com.andrerinas.openheadunit.utils.Settings.ProjectionPlatform.ANDROID_AUTO);
                startActivity(receiver);
            })
            .setNegativeButton("Cerrar", null).create();
        projectionDialog = dialog;
        dialog.setOnDismissListener(window -> {
            projectionDialog = null;
            projectionMode = null;
        });
        dialog.setOnShowListener(window -> dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
            .setOnClickListener(view -> requestBluetooth()));
        dialog.show();
    }

    private String projectionStatus(String mode) {
        UsbManager usb = getSystemService(UsbManager.class);
        boolean carPlay = "CarPlay".equals(mode);
        StringBuilder result = new StringBuilder();
        if (usb == null || usb.getDeviceList().isEmpty()) {
            result.append("USB: sin dispositivo externo visible. Para conectar por cable, usa el puerto de datos de la central.");
        } else {
            for (UsbDevice device : usb.getDeviceList().values()) {
                int vendor = device.getVendorId();
                int product = device.getProductId();
                String identity = String.format(Locale.ROOT, "%04X:%04X", vendor, product);
                result.append(identity).append(" · ").append(classifyUsb(vendor, product, carPlay)).append('\n');
            }
        }
        String[] radios = connectionStates();
        return result.toString().trim()
            + "\n\nConexión inalámbrica\nBluetooth: " + radios[1] + "\nWi-Fi: " + radios[2]
            + "\n\nAbre el receptor integrado para elegir el transporte y completar la configuración.";
    }

    static String classifyUsb(int vendor, int product, boolean carPlay) {
        if (vendor == 0x05ac) {
            return carPlay ? "Dispositivo USB Apple; CarPlay por confirmar." : "Dispositivo USB Apple.";
        }
        if (vendor == 0x18d1 && (product == 0x2d00 || product == 0x2d01)) {
            return carPlay ? "Android en modo accesorio." : "Android en modo accesorio; Android Auto por confirmar.";
        }
        return "Dispositivo visible; compatibilidad por confirmar.";
    }

    private void openSystemSettings(String action) {
        try {
            startActivity(new Intent(action));
        } catch (android.content.ActivityNotFoundException | SecurityException error) {
            Toast.makeText(this, "Esta central no ofrece ese ajuste.", Toast.LENGTH_LONG).show();
        }
    }

    private void discoverDlna() {
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Dispositivos DLNA")
            .setMessage("Buscando en la red local…").setNegativeButton("Cerrar", null).show();
        Thread worker = new Thread(() -> {
            String result;
            try {
                java.util.List<String> devices = DlnaDiscovery.scan(getApplicationContext());
                result = devices.isEmpty()
                    ? "No se recibieron respuestas de dispositivos DLNA en esta red."
                    : android.text.TextUtils.join("\n", devices);
            } catch (java.io.IOException error) {
                String message = error.getMessage();
                result = message != null && message.startsWith("Conecta esta central") ? message
                    : "No se pudo completar la búsqueda en la red local.";
            } catch (SecurityException error) {
                result = "Android no permitió el acceso a la red local.";
            }
            String message = result;
            runOnUiThread(() -> {
                if (!isFinishing() && dialog.isShowing()) dialog.setMessage(message);
            });
        }, "IConnect DLNA");
        dialog.setOnDismissListener(window -> worker.interrupt());
        worker.start();
    }

    private void chooseMedia() {
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        picker.addCategory(Intent.CATEGORY_OPENABLE);
        picker.setType("*/*");
        picker.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"video/*", "audio/*"});
        try {
            startActivityForResult(picker, 2);
        } catch (android.content.ActivityNotFoundException error) {
            Toast.makeText(this, "Android no ofrece un selector de archivos.", Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == 2 && result == RESULT_OK && data != null && data.getData() != null) {
            playMedia(data.getData());
        }
    }

    private void playMedia(Uri uri) {
        startActivity(new Intent(this, MediaActivity.class).setData(uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
    }

    private void openMediaUrl() {
        EditText field = new EditText(this);
        field.setHint("https://…");
        field.setSingleLine();
        field.setInputType(android.text.InputType.TYPE_CLASS_TEXT
            | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        new AlertDialog.Builder(this).setTitle("Abrir URL de medios").setView(field)
            .setPositiveButton("Abrir", (dialog, choice) -> {
                Uri uri = Uri.parse(field.getText().toString().trim());
                if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {
                    Toast.makeText(this, "Introduce una URL HTTPS válida", Toast.LENGTH_LONG).show();
                    return;
                }
                playMedia(uri);
            }).setNegativeButton("Cancelar", null).show();
    }

    private void addStatus(LinearLayout target, String name, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(8), dp(10), dp(8));
        TextView key = label(name, 17, MINT);
        row.addView(key, new LinearLayout.LayoutParams(dp(115), -2));
        row.addView(label(value, 16, MUTED));
        target.addView(row);
    }

    private TextView label(String text, int size, int color) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(size);
        label.setTextColor(color);
        return label;
    }

    private Button button(String text, Runnable action) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setOnClickListener(view -> action.run());
        return button;
    }

    private int dp(int pixels) {
        return Math.round(getResources().getDisplayMetrics().density * pixels);
    }
}
