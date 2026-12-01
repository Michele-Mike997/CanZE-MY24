/*
 * Copyright (C) 2015 - The CanZE Team (http://canze.fisch.lu)
 * Copyright (C) 2024 - Martino Michele
 *
 * Modified by Michele (2024):
 * - Modifiche per veicoli Spring Model Year 24 (Phase2)
 * - Scrittura del gestore di scrittura log e test files
 * - Riscrittura test OBD e Migliorato lettura dati per OBD di fascia media
 * - Modifica campi da poter monitorare (tutti i presenti nell'asset)
 * - Molte altre piccole migliorie come icone colorate etc.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */

package mike.canze.activities;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.preference.PreferenceManager;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

import mike.canze.R;
import mike.canze.actors.Field;
import mike.canze.actors.Fields;
import mike.canze.actors.Frames;
import mike.canze.actors.UriHelper;
import mike.canze.bluetooth.BluetoothManager;
import mike.canze.interfaces.DebugListener;
import mike.canze.interfaces.FieldListener;

import static mike.canze.activities.MainActivity.TOAST_NONE;
import static mike.canze.activities.MainActivity.debug;
import static mike.canze.activities.MainActivity.toast;

public class ResearchActivity extends CanzeActivity implements FieldListener, DebugListener {

    // --- Variabili di Istanza ---
    private ArrayList<Field> fields;
    private final HashMap<String, TextView> viewsBySid = new HashMap<>();
    private final boolean savedFieldLogMode = MainActivity.fieldLogMode;
    private int firstEmptyRow = 0;

    private ActivityResultLauncher<Intent> openFileLauncher;
    private ActivityResultLauncher<Intent> createFileLauncher;

    private static final String CSV_MIME_TYPE = "text/comma-separated-values";
    private static final String FILENAME = "_Research.csv";
    private static final String PREF_RESEARCH_FILE_URI = "research_file_uri";

    private boolean isPickerLaunched = false;

    // --- Metodi del Ciclo di Vita (Lifecycle Methods) ---

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_research);
        fields = new ArrayList<>();

        // Launcher per CREARE un file
        createFileLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    isPickerLaunched = false; // Il flusso è comunque terminato
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        Uri uri = result.getData().getData();
                        if (uri != null) {
                            writeHeaderToNewFile(uri); // Scrive l'intestazione
                            handleFileSelection(uri);  // E poi gestisce il file
                        } else {
                            toast(TOAST_NONE, "Errore: URI del file nullo dopo la creazione.");
                            finish();
                        }
                    } else {
                        toast(TOAST_NONE, "Creazione del file annullata. Activity chiusa.");
                        finish();
                    }
                });

        // Launcher per APRIRE un file
        openFileLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    // NON resettare isPickerLaunched qui se l'utente annulla
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        isPickerLaunched = false; // Il flusso è terminato con successo
                        handleFileSelection(result.getData().getData());
                    } else {
                        // L'utente ha annullato la selezione, quindi chiediamo conferma prima di creare.
                        // isPickerLaunched resta true.
                        showCreateFileConfirmationDialog();
                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Evita di rieseguire la logica se un picker è già stato avviato o se l'activity viene ripresa
        if (isPickerLaunched) return;

        Uri savedUri = getSavedUri();
        // --- MODIFICA CHIAVE ---
        // Controlla se il file è realmente accessibile, non solo se abbiamo un permesso salvato.
        if (savedUri != null && isUriFileAccessible(savedUri)) {
            loadResearchData(savedUri);
        } else {
            // Se non c'è un URI valido o il file è stato cancellato, avvia il processo di selezione/creazione.
            isPickerLaunched = true;
            launchOpenFilePicker();
        }
    }

    @Override
    protected void onDestroy() {
        debug("Research.onDestroy");
        if (MainActivity.device != null) MainActivity.device.stopAndJoin();
        Frames.getInstance().load();
        Fields.getInstance().load();
        MainActivity.fieldLogMode = savedFieldLogMode;
        if (MainActivity.device != null) {
            MainActivity.device.initConnection();
            MainActivity.getInstance().registerApplicationFields();
        }
        super.onDestroy();
    }

    // --- Metodi Privati di Logica ---

    private void showCreateFileConfirmationDialog() {
        // Costruisce il messaggio dinamicamente
        String message = "Nessun file _Research.csv selezionato.\n\nVuoi crearne uno nuovo nella cartella "
                + Environment.DIRECTORY_DOWNLOADS + "/" + UriHelper.DEFAULT_SUBFOLDER + "?";

        new AlertDialog.Builder(this)
                .setTitle("Crea nuovo file")
                .setMessage(message) // Usa la stringa dinamica
                .setPositiveButton("Crea", (dialog, which) -> {
                    // isPickerLaunched è già true, non serve cambiarlo
                    launchCreateFilePicker();
                })
                .setNegativeButton("Annulla", (dialog, which) -> {
                    isPickerLaunched = false; // Il flusso è stato annullato, resetta il flag
                    finish(); // Chiude l'activity se l'utente annulla
                })
                .setOnCancelListener(dialog -> {
                    isPickerLaunched = false; // Il flusso è stato annullato, resetta il flag
                    finish(); // Gestisce anche il caso in cui l'utente tocca fuori dal dialogo
                })
                .show();
    }

    private void handleFileSelection(Uri fileUri) {
        if (fileUri == null) {
            toast(TOAST_NONE, "Errore: URI del file nullo.");
            finish();
            return;
        }
        try {
            // Ottieni permessi persistenti
            getContentResolver().takePersistableUriPermission(fileUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            saveUri(fileUri); // Salva l'URI per le sessioni future
            loadResearchData(fileUri);
        } catch (SecurityException e) {
            toast(TOAST_NONE, "Errore di sicurezza. Impossibile ottenere accesso persistente al file.");
            finish();
        }
    }

    private void launchOpenFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(CSV_MIME_TYPE);
        toast(TOAST_NONE, "Seleziona un file " + FILENAME + " esistente");
        openFileLauncher.launch(intent);
    }

    private void launchCreateFilePicker() {
        // Prima di lanciare il selettore, ci assicuriamo che la cartella di default esista.
        // Questo è un trucco che funziona su Android 10+ (Q) creando e cancellando un file fittizio.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                ContentResolver resolver = getContentResolver();
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + UriHelper.DEFAULT_SUBFOLDER);
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, ".canze_dir_check"); // File temporaneo
                values.put(MediaStore.MediaColumns.IS_PENDING, 1);

                Uri dummyUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);

                if (dummyUri != null) {
                    // La cartella è stata creata. Ora cancelliamo il file fittizio.
                    resolver.delete(dummyUri, null, null);
                }
            } catch (Exception e) {
                // Se questo fallisce, l'esperienza utente sarà quella di prima (la cartella non viene creata).
                // È un tentativo "best-effort".
                debug("Could not ensure default directory exists: " + e.getMessage());
            }
        }

        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(CSV_MIME_TYPE);
        intent.putExtra(Intent.EXTRA_TITLE, FILENAME);

        // Suggerisci la cartella di default
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            String initialPath = "content://com.android.externalstorage.documents/document/primary:"
                    + Environment.DIRECTORY_DOWNLOADS + "/" + UriHelper.DEFAULT_SUBFOLDER;
            Uri initialUri = Uri.parse(initialPath);
            intent.putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI, initialUri);
        }

        toast(TOAST_NONE, "Salva il nuovo file " + FILENAME);
        createFileLauncher.launch(intent);
    }

    // --- Metodi di gestione URI e Permessi ---

    private void saveUri(Uri uri) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        prefs.edit().putString(PREF_RESEARCH_FILE_URI, uri.toString()).apply();
    }

    private Uri getSavedUri() {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        String uriString = prefs.getString(PREF_RESEARCH_FILE_URI, null);
        if (uriString != null) {
            return Uri.parse(uriString);
        }
        return null;
    }

    /**
     * Controlla se un URI è ancora valido e accessibile tentando di aprirlo.
     * Questo è molto più affidabile che controllare solo i permessi persistenti.
     */
private boolean isUriFileAccessible(Uri uri) {
    if (uri == null) {
        return false;
    }
    try (ParcelFileDescriptor pfd = getContentResolver().openFileDescriptor(uri, "r")) {
        // If pfd is not null, the file exists and is readable.
        // The try-with-resources handles closing it.
        return pfd != null;
    } catch (FileNotFoundException e) {
        // This is the expected error if the file has been deleted.
        debug("File not found for URI: " + uri);
        // Clean up the invalid preference
        saveUri(null);
        return false;
    } catch (SecurityException e) {
        // Could happen if permissions were somehow revoked.
        debug("Security exception for URI: " + uri);
        return false;
    } catch (IOException e) {
        // This catches the exception from the implicit pfd.close() call.
        debug("Error closing the file descriptor for URI: " + uri);
        return false;
    }
}

    private boolean writeHeaderToNewFile(Uri uri) {
        try (OutputStream os = getContentResolver().openOutputStream(uri, "w")) {
            if (os != null) {
                // Aggiunto \n alla fine della stringa dell'header
                String header = "# SID,real ECU,bit start,bit stop,risoluzione,offset,unità,PID rich,PID risp,opzione,descrizione,campi_stato\n";
                os.write(header.getBytes(StandardCharsets.UTF_8));
                return true;
            }
        } catch (Exception e) {
            toast(TOAST_NONE, "Impossibile scrivere l'intestazione: " + e.getMessage());
        }
        return false;
    }

    // --- Metodi di caricamento e visualizzazione dati (invariati) ---

    private void loadResearchData(Uri fileUri) {
        displayProgressSpinner(true, R.id.progressBar_cyclic);
        new Thread(() -> {
            ensureBluetoothConnected();
            runOnUiThread(() -> {
                if (MainActivity.device != null) MainActivity.device.stopAndJoin();
                Frames.getInstance().load();

                try {
                    Fields.getInstance().load(this, fileUri);
                } catch (Exception e) {
                    toast(TOAST_NONE, "Ricerca: impossibile caricare il file selezionato.");
                    Fields.getInstance().load();
                    finish();
                    displayProgressSpinner(false, R.id.progressBar_cyclic);
                    return;
                }

                MainActivity.fieldLogMode = true;
                if (MainActivity.device != null) {
                    MainActivity.device.initConnection();
                    MainActivity.getInstance().registerApplicationFields();
                }

                ArrayList<Field> loadedFields = Fields.getInstance().getAllFields();
                if (loadedFields != null) {
                    this.fields = loadedFields;
                }

                TextView tv;
                for (firstEmptyRow = 0; firstEmptyRow < fields.size(); firstEmptyRow++) {
                    Field field = fields.get(firstEmptyRow);
                    if (field != null && firstEmptyRow <= 19) {
                        fillView("textResL" + String.format(Locale.US, "%02d", firstEmptyRow), field.getName() + " (" + field.getUnit() + ")");
                        tv = findViewById(getResources().getIdentifier("textResV" + String.format(Locale.US, "%02d", firstEmptyRow), "id", getPackageName()));
                        fillView(tv, "-");
                        viewsBySid.put(field.getSID(), tv);
                    }
                }
                initListeners();
                displayProgressSpinner(false, R.id.progressBar_cyclic);
            });
        }).start();
    }

    protected void initListeners() {
        MainActivity.getInstance().setDebugListener(this);
        if (fields != null) {
            for (Field field : fields) {
                if (field != null) {
                    addField(field);
                }
            }
        }
    }

    private void fillView(final String id, final String msg) {
        TextView tv = findViewById(getResources().getIdentifier(id, "id", getPackageName()));
        fillView(tv, msg);
    }

    private void fillView(final TextView tv, final String msg) {
        if (tv == null) return;
        runOnUiThread(() -> tv.setText(msg));
    }

    @Override
    public void onFieldUpdateEvent(final Field field) {
        if (viewsBySid.containsKey(field.getSID())) {
            TextView tv = viewsBySid.get(field.getSID());
            if (tv != null) {
                if (field.isString()) {
                    fillView(tv, field.getStringValue());
                } else {
                    double val = field.getValue();
                    fillView(tv, Double.isNaN(val) ? "Nan" : String.format(Locale.getDefault(), "%." + field.getDecimals() + "f", val));
                }
            }
        }
    }
}