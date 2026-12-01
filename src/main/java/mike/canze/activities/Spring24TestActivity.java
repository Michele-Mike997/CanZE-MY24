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

import android.annotation.SuppressLint;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import mike.canze.R;
import mike.canze.actors.Ecu;
import mike.canze.actors.Ecus;
import mike.canze.actors.Field;
import mike.canze.actors.Fields;
import mike.canze.actors.Frame;
import mike.canze.actors.Frames;
import mike.canze.actors.Message;
import mike.canze.actors.StoppableThread;
import mike.canze.actors.UriHelper;
import mike.canze.interfaces.DebugListener;
import mike.canze.interfaces.FieldListener;

import static mike.canze.activities.MainActivity.debug;

public class Spring24TestActivity extends CanzeActivity implements FieldListener, DebugListener {

    // displays firmware version of all eCU, or
    // writes firmware version of all ECUs to a CSv

    private StoppableThread queryThread;
    private BufferedWriter bufferedDumpWriter = null;
    private boolean dumpInProgress = false;
    private Uri dumpUri = null;
    private long ticker = 0;

    @SuppressLint("StringFormatMatches")

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_firmware);

        final Button btnCsvSave = findViewById(R.id.csvFirmware);
        btnCsvSave.setOnClickListener(v -> doGetAllFirmware());

        new Thread(() -> {
            if (MainActivity.device != null) {
                // stop the poller thread
                // note tht for the ZE50, the gateway is now not triggered
                MainActivity.device.stopAndJoin();
            }
        }).start();
    }


    private void doGetAllFirmware(){
        // try to stop previous thread
        if(queryThread!=null) {
            if (queryThread.isAlive()) {
                queryThread.tryToStop();
                try {
                    queryThread.join();
                } catch (Exception e) {
                    MainActivity.debug(e.getMessage());
                }
            }
        }

        queryThread = new StoppableThread(() -> {
            freezeOrientation();
            Frame frame;

            displayProgress(true, R.id.progressBar_cyclic, R.id.csvFirmware);
            // re-initialize the device
            if (!MainActivity.device.initDevice(1)) {
                return;
            }

            Ecus.getInstance().load("Spring_MY24/_Ecus.csv");
            Frames.getInstance().load("Spring_MY24/_Frames.csv");
            Fields.getInstance().load("Spring_MY24/_Fields.csv");

            createDump();
            try {
                ticker = Calendar.getInstance().getTimeInMillis();
                log("ECU, Version Type, Version data");

                if (MainActivity.isPh2() && MainActivity.pokeSecureGateway) {
                    frame = getFrame(0x18daf1d2, "5003"); // open the gateway, as the poller is stopped
                    queryFrameWithRetry(frame, 3);
                }

                for (Ecu ecu : Ecus.getInstance().getAllEcus()) {
                    // see if we need to stop right now
                    if (((StoppableThread) Thread.currentThread()).isStopped()) break;
                    if (ecu.getFromId() > 0 && (ecu.getFromId() < 0x800 || ecu.getFromId() >= 0x900)) {
                        keepAlive();
                        if (ecu.getSessionRequired()) {
                            frame = getFrame(ecu.getFromId(), ecu.getStartDiag()); // open the ecu, as the poller is stopped
                            queryFrameWithRetry(frame, 3);
                        }
                        processOneEcu(ecu, 0, 0, 0, 0);
                    }
                }
            } finally {
                closeDump();
            }
            displayProgress(false, R.id.progressBar_cyclic, R.id.csvFirmware);
        });
        queryThread.start();
    }

    private void processOneEcu (Ecu ecu, int idDiag, int idSupplier, int idSoft, int idVersion) {
        boolean success = false;

        // Approccio 1: Frame unico "6180" (contiene DiagVersion, SupplierID, ECUsoft, ECUSoftVer)
        Frame frame6180 = getFrame(ecu.getFromId(), "6180");
        if (frame6180 != null) {
            Frame result = queryFrameWithRetry(frame6180, 3);
            if (result != null) {
                success = true;
                for (Field field : result.getAllFields()) {
                    switch (field.getFrom()) {
                        case 56:
                            setSoftwareValue(idDiag, field, ecu.getMnemonic() + ", DiagVersion");
                            break;
                        case 64:
                            setSoftwareValue(idSupplier, field, ecu.getMnemonic() + ", SupplierID");
                            break;
                        case 128:
                            setSoftwareValue(idSoft, field, ecu.getMnemonic() + ", ECUsoft");
                            break;
                        case 144:
                            setSoftwareValue(idVersion, field, ecu.getMnemonic() + ", ECUSoftVer");
                            break;
                    }
                }
            }
        }

        // Approccio 2: Frame separati se l'approccio 1 non è presente o ha fallito dopo 3 tentativi
        if (!success) {
            Frame fDiag = getFrame(ecu.getFromId(), "62f1a0");
            if (fDiag != null) {
                Frame res = queryFrameWithRetry(fDiag, 3);
                if (res != null && !res.getAllFields().isEmpty()) {
                    success = true;
                    setSoftwareValue(idDiag, res.getAllFields().get(0), ecu.getMnemonic() + ", DiagVersion");
                }
            }

            Frame fSupplier = getFrame(ecu.getFromId(), "62f18a");
            if (fSupplier != null) {
                Frame res = queryFrameWithRetry(fSupplier, 3);
                if (res != null && !res.getAllFields().isEmpty()) {
                    success = true;
                    setSoftwareValue(idSupplier, res.getAllFields().get(0), ecu.getMnemonic() + ", SupplierID");
                }
            }

            Frame fSoft = getFrame(ecu.getFromId(), "62f194");
            if (fSoft != null) {
                Frame res = queryFrameWithRetry(fSoft, 3);
                if (res != null && !res.getAllFields().isEmpty()) {
                    success = true;
                    setSoftwareValue(idSoft, res.getAllFields().get(0), ecu.getMnemonic() + ", ECUsoft:");
                }
            }

            Frame fVersion = getFrame(ecu.getFromId(), "62f195");
            if (fVersion != null) {
                Frame res = queryFrameWithRetry(fVersion, 3);
                if (res != null && !res.getAllFields().isEmpty()) {
                    success = true;
                    setSoftwareValue(idVersion, res.getAllFields().get(0), ecu.getMnemonic() + ", ECUSoftVer:");
                }
            }
        }

        // Se dopo 3 tentativi non è stato possibile ottenere risposta dall'ECU
        if (!success) {
            String commError = ecu.getMnemonic() + ", Errore di comunicazione (3 tentativi falliti)";
            if (idDiag == 0) {
                log(commError);
            } else {
                runOnUiThread(() -> {
                    TextView tv = findViewById(idDiag);
                    if (tv != null) {
                        tv.setText(commError);
                    }
                });
            }
        }
    }

    private Frame getFrame (int fromId, String responseId) {
        Frame frame = Frames.getInstance().getById(fromId, responseId);
        if (frame == null) {
            MainActivity.getInstance().dropDebugMessage(String.format(Locale.getDefault(), "Frame for this ECU %X.%s not found", fromId, responseId));
            return null;
        }
        MainActivity.getInstance().dropDebugMessage(frame.getFromIdHex() + "." + frame.getResponseId());
        return frame;
    }

    private Frame queryFrame (Frame frame) {
        if (frame == null) return null;
        Message message = MainActivity.device.requestFrame(frame); //  field.getFrame());
        if (message.isError()) {
            MainActivity.getInstance().dropDebugMessage(message.getError());
            return null;
        }

        MainActivity.debug("msg:" + message.getData());

        message.onMessageCompleteEvent(); // set the value of all fields in the frame of this message
        return frame;
    }

    private Frame queryFrameWithRetry(Frame frame, int maxRetries) {
        if (frame == null) return null;
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            if (Thread.currentThread() instanceof StoppableThread && ((StoppableThread) Thread.currentThread()).isStopped()) {
                break;
            }
            Frame result = queryFrame(frame);
            if (result != null) {
                return result;
            }
            if (attempt < maxRetries) {
                try {
                    Thread.sleep(150);
                } catch (InterruptedException ignored) {}
            }
        }
        return null;
    }

    private void setSoftwareValue(final int id, final Field field, final String label) {
        final String toDisplay;
        if (field == null) {
            toDisplay = "";
        } else if (field.isString()) {
            toDisplay = label + ":" + field.getStringValue();
        } else if ((field.getTo() - field.getFrom()) < 8) {
            toDisplay = label + String.format(Locale.getDefault(), ":%02X", (int)field.getValue());
        } else {
            toDisplay = label + String.format(Locale.getDefault(), ":%04X", (int)field.getValue());
        }

        if (id == 0) { //log
            log (toDisplay);
            return;
        }

        runOnUiThread(() -> {
            TextView tv = findViewById(id);
            if (tv != null) {
                tv.setText(toDisplay);
            }
        });
    }

    private void log(String text) {
        if (!dumpInProgress) return;
        try {
            bufferedDumpWriter.append(text);
            bufferedDumpWriter.append(System.getProperty("line.separator"));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void createDump() {
        dumpInProgress = false;

        SimpleDateFormat sdf = new SimpleDateFormat(MainActivity.getStringSingle(R.string.format_YMDHMS), Locale.getDefault());
        String fileName = "Spring24_Firmwares-" + sdf.format(Calendar.getInstance().getTime()) + ".csv";

        try {
            dumpUri = UriHelper.createPublicDownloadUri(this, fileName, "text/csv");
            OutputStream os = null;
            if (dumpUri != null) {
                if ("file".equals(dumpUri.getScheme()) && dumpUri.getPath() != null) {
                    File file = new File(dumpUri.getPath());
                    os = new java.io.FileOutputStream(file);
                } else {
                    os = getContentResolver().openOutputStream(dumpUri);
                }
            }
            if (os != null) {
                bufferedDumpWriter = new BufferedWriter(new OutputStreamWriter(os, StandardCharsets.UTF_8));
                dumpInProgress = true;
                if (!isFinishing())
                    MainActivity.toast(MainActivity.TOAST_NONE, MainActivity.getStringSingle(R.string.format_DumpWriting), fileName);
                debug("Spring24TestActivity.createDump: File created via UriHelper: " + fileName);
            } else {
                debug("Spring24TestActivity.createDump: Failed to obtain OutputStream for dump file");
            }
        } catch (Exception e) {
            e.printStackTrace();
            debug("Spring24TestActivity.createDump: Error creating dump file: " + e.getMessage());
        }
    }

    private void keepAlive() {
        if (Calendar.getInstance().getTimeInMillis() < ticker) return; // then, quit if no timeout
        ticker = ticker + 3000;
    }

    private void closeDump() {
        try {
            if (dumpInProgress && bufferedDumpWriter != null) {
                bufferedDumpWriter.flush();
                bufferedDumpWriter.close();
                bufferedDumpWriter = null;
                dumpInProgress = false;
                if (dumpUri != null) {
                    UriHelper.finalizePendingUri(this, dumpUri);
                    dumpUri = null;
                }
                if (!isFinishing())
                    MainActivity.toast(MainActivity.TOAST_NONE, R.string.message_DumpDone);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onDestroy() {

        // stop the query thread if still running
        if(queryThread!=null)
            if(queryThread.isAlive()) {
                queryThread.tryToStop();
                try {
                    queryThread.join();
                }
                catch(Exception e)
                {
                    MainActivity.debug(e.getMessage());
                }
            }

        closeDump();

        // Reload the frame & timings
        Ecus.getInstance().load();
        Frames.getInstance().load();
        Fields.getInstance().load();

        // restart the poller
        if (MainActivity.device != null) {
            MainActivity.device.initConnection();
            MainActivity.getInstance().registerApplicationFields();
        }

        super.onDestroy();
    }

    protected void initListeners () {
        MainActivity.getInstance().setDebugListener(this);
    }
    @Override
    public void onFieldUpdateEvent(final Field field) {
        // do nothing, no fields will be updated
    }
}
