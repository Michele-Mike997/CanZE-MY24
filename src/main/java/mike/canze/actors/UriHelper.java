/*
 * Copyright (C) 2024 - Martino Michele
 *
 * This file is part of CanZE (Spring Phase 2 fork).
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

        package mike.canze.actors;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences; 
import android.preference.PreferenceManager; 
import android.content.UriPermission;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import android.content.ContentValues;

import java.io.File;
import java.util.List;

/**
 * Classe di utilità per gestire la selezione e la creazione di file e directory
 * tramite lo Storage Access Framework (SAF) in modo centralizzato e compatibile con Android 10+.
 */
public class UriHelper {
    private final ActivityResultLauncher<Intent> openFileLauncher;
    private final ActivityResultLauncher<Intent> createFileLauncher;
    private final AppCompatActivity activity;
    private final UriResultListener listener;
    private String currentMimeType;
    private String currentFileName;
    // ** DEFINIAMO LA CARTELLA DI DEFAULT **
    public static final String DEFAULT_SUBFOLDER = "CanZe_MY24";

    /**
     * Interfaccia per notificare l'Activity/Fragment chiamante quando un URI è stato ottenuto
     * con successo o quando l'operazione è stata annullata.
     */
    public interface UriResultListener {
        void onUriResult(Uri uri, String mimeType, String fileName); // Passiamo anche il tipo e nome per flessibilità
    }

    public UriHelper(AppCompatActivity activity, UriResultListener listener) {
        this.activity = activity;
        this.listener = listener;

        // Launcher per la creazione di un nuovo file (ACTION_CREATE_DOCUMENT)
        this.createFileLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        handleUriSelection(result.getData().getData());
                    } else {
                        // Notifica al listener che l'operazione è stata annullata
                        listener.onUriResult(null, null, null);
                    }
                });

        // Launcher per l'apertura di un file esistente (ACTION_OPEN_DOCUMENT)
        this.openFileLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        handleUriSelection(result.getData().getData());
                    } else {
                        // Notifica al listener che l'operazione è stata annullata
                        listener.onUriResult(null, null, null);
                    }
                });
    }

    /**
     * Gestisce l'URI selezionato, ottiene i permessi persistenti e notifica il listener.
     */
    private void handleUriSelection(Uri fileUri) {
        if (fileUri == null) {
            listener.onUriResult(null, null, null);
            return;
        }
        try {
            // Ottieni permessi persistenti per lettura e scrittura sull'URI
            final int takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
            activity.getContentResolver().takePersistableUriPermission(fileUri, takeFlags);

            // Notifica il listener con l'URI ottenuto e i metadati salvati
            listener.onUriResult(fileUri, this.currentMimeType, this.currentFileName);
        } catch (SecurityException e) {
            e.printStackTrace();
            // Notifica fallimento
            listener.onUriResult(null, null, null);
        }
    }

    /**
     * Lancia il selettore di sistema per aprire un documento esistente.
     * @param mimeType Il tipo MIME del file da cercare (es. "text/csv").
     */
    public void launchOpenFilePicker(String mimeType) {
        this.currentMimeType = mimeType;
        this.currentFileName = null; 
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(mimeType);
        openFileLauncher.launch(intent);
    }

    /**
     * Lancia il selettore di sistema per creare un nuovo documento.
     * @param mimeType Il tipo MIME del file da creare.
     * @param defaultFileName Il nome predefinito per il nuovo file.
     */
    public void launchCreateFilePicker(String mimeType, String defaultFileName) {
        this.currentMimeType = mimeType;
        this.currentFileName = defaultFileName;
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(mimeType);
        intent.putExtra(Intent.EXTRA_TITLE, defaultFileName);
        // Nota: non impostiamo un URI di directory iniziale qui, perché l'utente è libero di scegliere.
        // La logica si applica principalmente al salvataggio "silenzioso".
        createFileLauncher.launch(intent);
    }

    // --- METODI STATICI DI UTILITÀ ---
    // Questi metodi possono essere chiamati da qualsiasi punto dell'app senza creare un'istanza di UriHelper.

    /**
     * Salva un URI nelle SharedPreferences per un facile recupero.
     * @param context Contesto dell'applicazione.
     * @param preferenceKey La chiave univoca per questa preferenza.
     * @param uri L'URI da salvare.
     */
    public static void saveUriToPreferences(Context context, String preferenceKey, Uri uri) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        prefs.edit().putString(preferenceKey, uri.toString()).apply();
    }

    /**
     * Recupera un URI salvato dalle SharedPreferences.
     * @param context Contesto dell'applicazione.
     * @param preferenceKey La chiave univoca della preferenza da recuperare.
     * @return L'URI salvato o null se non trovato.
     */
    public static Uri getUriFromPreferences(Context context, String preferenceKey) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        String uriString = prefs.getString(preferenceKey, null);
        if (uriString != null) {
            return Uri.parse(uriString);
        }
        return null;
    }

    /**
     * Controlla se l'app ha ancora un permesso persistente per un dato URI.
     * @param context Contesto dell'applicazione.
     * @param uri L'URI da controllare.
     * @return true se il permesso esiste, altrimenti false.
     */
    public static boolean hasUriPermission(Context context, Uri uri) {
        if (uri == null) return false;
        List<UriPermission> persistedUriPermissions = context.getContentResolver().getPersistedUriPermissions();
        for (UriPermission permission : persistedUriPermissions) {
            if (permission.getUri().equals(uri) && permission.isReadPermission() && permission.isWritePermission()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Crea un URI per un nuovo file nella cartella Download pubblica (compatibile con Android 10+).
     * Questo metodo è utile per salvataggi "silenziosi" senza interazione dell'utente.
     * @param context Contesto dell'applicazione.
     * @param fileName Nome del file da creare.
     * @param mimeType Tipo MIME del file (es. "text/csv").
     * @return L'URI del file creato o null in caso di errore.
     */
    /**
     * Crea un URI per un nuovo file nella sottocartella pubblica Download/CanZe_MY24.
     * Questo è il cuore della nuova logica.
     */
    public static Uri createPublicDownloadUri(Context context, String fileName, String mimeType) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues contentValues = new ContentValues();
            contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
            contentValues.put(MediaStore.MediaColumns.MIME_TYPE, mimeType);
            String relativePath = Environment.DIRECTORY_DOWNLOADS + File.separator + DEFAULT_SUBFOLDER;
            contentValues.put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath);
            contentValues.put(MediaStore.MediaColumns.IS_PENDING, 1);

            try {
                return context.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues);
            } catch (Exception e) {
                try {
                    contentValues.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                    return context.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues);
                } catch (Exception e2) {
                    e2.printStackTrace();
                    return null;
                }
            }
        } else {
            // Android 9 and below (API < 29)
            try {
                File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), DEFAULT_SUBFOLDER);
                if (!dir.exists()) {
                    dir.mkdirs();
                }
                File file = new File(dir, fileName);
                if (!file.exists()) {
                    file.createNewFile();
                }
                return Uri.fromFile(file);
            } catch (Exception e) {
                e.printStackTrace();
                return null;
            }
        }
    }

    /**
     * Finalizza un file creato con `createPublicDownloadUri` (solo per Android 10+).
     * Rimuove il flag IS_PENDING, rendendo il file visibile e accessibile da altre app.
     * @param context Contesto dell'applicazione.
     * @param uri L'URI del file da finalizzare.
     */
    public static void finalizePendingUri(Context context, Uri uri) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && uri != null) {
            try {
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.IS_PENDING, 0); // Rimuove lo stato "in attesa"
                context.getContentResolver().update(uri, values, null, null);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
