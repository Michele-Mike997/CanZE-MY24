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
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
// import android.view.View.OnClickListener;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.net.Uri;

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

import mike.canze.BuildConfig;
import mike.canze.R;
import mike.canze.actors.Ecu;
import mike.canze.actors.Ecus;
import mike.canze.actors.Field;
import mike.canze.actors.Fields;
import mike.canze.actors.Frame;
import mike.canze.actors.Frames;
import mike.canze.actors.Message;
import mike.canze.actors.StoppableThread;
import mike.canze.bluetooth.BluetoothManager;
import mike.canze.actors.UriHelper;

import static mike.canze.activities.MainActivity.debug;


public class AllDataActivity extends CanzeActivity {

    // queries all known fields for

    private TextView textView;
    private BufferedWriter bufferedDumpWriter = null;
    private boolean dumpInProgress = false;
    private Uri dumpUri = null;
    private StringBuffer resultbuffer;
    private int bufferedLines = 0;

    private StoppableThread queryThread;
    private long ticker = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alldata);

        textView = findViewById(R.id.textResult);

        ArrayAdapter<String> arrayAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        for (Ecu ecu : Ecus.getInstance().getAllEcus()) {
            if (ecu.getFromId() > 0 && ecu.getFromId() != 0x800 && ecu.getFromId() != 0x801 &&
                    (!BuildConfig.BRANCH.equals("master") || (
                            !ecu.getAliases().contains("AIRBAG") &&
                                    !ecu.getAliases().contains("ESC"))
                    ))
            {
                arrayAdapter.add(ecu.getMnemonic()); // all reachable ECU's. 
            }
        }

        // display the list
        final Spinner spinnerEcu = findViewById(R.id.ecuList);
        spinnerEcu.setAdapter(arrayAdapter);

        final Button btnDiag = findViewById(R.id.allData);
        btnDiag.setOnClickListener(v -> {
            String mne = String.valueOf(spinnerEcu.getSelectedItem());
            Ecu ecu = Ecus.getInstance().getByMnemonic(mne);
            if (ecu != null) {
                dogetAllData(ecu);
            } else {
                appendResult("Can't find ECU:" + mne);
            }
        });

        setDoRestartQueueOnResume(false);
        new Thread(() -> {
            displayProgressSpinner(true, R.id.progressBar_cyclic);
            if (MainActivity.device != null) {
                // stop the poller thread
                MainActivity.device.stopAndJoin();
            }

            if (!ensureBluetoothConnected()) {
                appendResult(R.string.message_NoConnection);
            }
            displayProgressSpinner(false, R.id.progressBar_cyclic);
        }).start();
    }

    protected void initListeners() {
    }

    private void testerKeepalive() {
        ticker = Calendar.getInstance().getTimeInMillis();
    }

    // check if we need to ie keep the gateway open, keep diadnostic sessions, testerpresent, etc
    private void testerKeepalive(Ecu ecu) {
		if (!ecu.getSessionRequired() && !MainActivity.isPh2() ) return; // quit ticker if no gateway and no session
        if (Calendar.getInstance().getTimeInMillis() < ticker) return;   // then, quit if no timeout
        if (MainActivity.isPh2() && MainActivity.pokeSecureGateway) {
            // open the gateway
            MainActivity.device.requestFrame(Frames.getInstance().getById(0x18daf1d2, "5003"));
        }
        MainActivity.device.requestFrame(Frames.getInstance().getById(ecu.getFromId(), ecu.getStartDiag()));
        ticker = ticker + 3000;
    }

    private boolean testerInit(Ecu ecu) {
        if (!ecu.getSessionRequired()) return true;
        String filter = Integer.toHexString(ecu.getFromId());
        // we are a testerInit
        appendResult(MainActivity.getStringSingle(R.string.message_StartTestSession) + " (testerInit)");

        Field field = Fields.getInstance().getBySID(filter + "." + ecu.getStartDiag() + ".0");
        if (field != null) {
            // query the Field
            Message message = MainActivity.device.requestFrame(field.getFrame());
            if (!message.isError()) {
                String backRes = message.getData();
                // check the response
                if (backRes.toLowerCase().startsWith(ecu.getStartDiag())) {
                    testerKeepalive(); // start the keepalive timer
                    return true;
                } else {
                    appendResult("Start Diag Session, unexpected result [" + backRes + "]");
                }
            } else {
                appendResult("Start Diag Session, error result [" + message.getError() + "]");
            }
        } else {
            appendResult(R.string.message_NoTestSessionField);
        }
        return false;
    }


    private void dogetAllData(final Ecu ecu) {

        // try to stop previous thread
        if (queryThread != null) {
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

            // Stop responding to rotation
            freezeOrientation();
            // clear the screen
            clearResult();
            createDump(ecu);
            displayProgressSpinner(true, R.id.progressBar_cyclic);

            try {
                appendResult("Query " + ecu.getName() + " (renault ID:" + ecu.getRenaultId() + ")");

                // here initialize this particular ECU diagnostics fields
                try {
                    Frames.getInstance().load(ecu);
                    Fields.getInstance().load( MainActivity.getAssetPrefix() + ecu.getMnemonic() + "_Fields.csv");
                } catch (Exception e) {
                    appendResult(R.string.message_NoEcuDefinition);
                    // Reload the default frame & timings
                    Frames.getInstance().load();
                    Fields.getInstance().load();
                    // Don't care about DTC's and tests
                    return;
                }

                appendResult(R.string.message_SendingInit);

                // re-initialize the device with retry logic for noisy signals
                boolean initSuccess = false;
                for (int attempt = 0; attempt < 3; attempt++) {
                    if (MainActivity.device.initDevice(1)) {
                        initSuccess = true;
                        break;
                    }
                    try { Thread.sleep(200); } catch (InterruptedException e) { return; }
                }
                if (!initSuccess) {
                    appendResult(R.string.message_InitFailed);
                    displayProgressSpinner(false, R.id.progressBar_cyclic);
                    return;
                }

                testerInit(ecu);

                int consecutiveErrors = 0;
                int maxConsecutiveErrorsBeforeInit = 3;

                for (int i = 0; i < Frames.getInstance().getAllFrames().size(); i++) {
                    // see if we need to stop right now
                    if (((StoppableThread) Thread.currentThread()).isStopped()) break;

                    Frame frame = Frames.getInstance().get(i);
                    if (frame.getResponseId() != null && !frame.getResponseId().startsWith("5")) { // ship dtc commands and mode controls

                        testerKeepalive(ecu); // may need to set a keepalive/session

                        if (frame.getContainingFrame() != null || ecu.getFromId() == 0x801) { // only use subframes and free frames

                            // query the Frame
                            Message message = MainActivity.device.requestFrame(frame);
                            if (message.isError() && !message.isError7f()) {
                                // Retry once on error for noisy signals
                                try { Thread.sleep(50); } catch (InterruptedException e) { break; }
                                message = MainActivity.device.requestFrame(frame);
                            }

                            if (!message.isError()) { // isError is also true when a 7f is returned
                                consecutiveErrors = 0;
                                // process the frame by going through all the contained fields
                                // setting their values and notifying all listeners (there should be none)
                                message.onMessageCompleteEvent();
                                // output all the contained fields
                                for (Field field : frame.getAllFields()) {
                                    appendResultBuffered(field.getDebugValue());
                                }

                            } else {
                                consecutiveErrors++;
                                // for readability output all contained fields, but instead of the field value state the field error
                                for (Field field : frame.getAllFields()) {
                                    appendResultBuffered(field.getDebugValue(message.getError()));
                                }
                                if (!message.isError7f()) { // it makes no sense to re-initialize the device if a 7f is returned
                                    if (consecutiveErrors >= maxConsecutiveErrorsBeforeInit) {
                                        boolean reInitSuccess = false;
                                        for (int attempt = 0; attempt < 3; attempt++) {
                                            if (MainActivity.device.initDevice(1)) {
                                                reInitSuccess = true;
                                                break;
                                            }
                                            try { Thread.sleep(200); } catch (InterruptedException e) { break; }
                                        }
                                        if (!reInitSuccess) {
                                            appendResultBuffered(MainActivity.getStringSingle(R.string.message_InitFailed));
                                        }
                                        consecutiveErrors = 0; // continue instead of breaking
                                    }
                                }
                            }
                        }
                    }
                }
                appendResultBuffered(""); // empty buffer
            } finally {
                closeDump();
            }
            if (!isFinishing())
                MainActivity.toast(MainActivity.TOAST_NONE, R.string.message_DumpDone);
            displayProgressSpinner(false, R.id.progressBar_cyclic);
            // allow rotation again
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);

        });
        queryThread.start();
    }

    // Ensure all UI updates are done on the UiThread
    private void clearResult() {
        runOnUiThread(() -> textView.setText(""));
    }

    private void appendResultUI(String str) {
        final String localStr = str;
        runOnUiThread(() -> textView.append(localStr));
    }

    private void appendResultBuffered (String str) {
        // optimize speed and avoid ANRs by reducing UI work
        if (dumpInProgress) log(str);
        if (bufferedLines-- == 0 || str.isEmpty()) {
            if (resultbuffer != null) { // empty buffer
                appendResultUI(resultbuffer.toString());
            }
            resultbuffer = new StringBuffer();
            bufferedLines = 100;
        }
        resultbuffer.append(str).append("\n");
    }

    private void appendResult(String str) {
        if (dumpInProgress) log(str);
        appendResultUI(str);
    }

    private void appendResult(int strResource) {
        final String localStr = MainActivity.getStringSingle(strResource);
        appendResult(localStr);
    }

    private void log(String text) {
        if (!dumpInProgress || bufferedDumpWriter == null) return;
        try {
            bufferedDumpWriter.append(text);
            bufferedDumpWriter.append(System.getProperty("line.separator"));
            bufferedDumpWriter.flush();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void createDump(Ecu ecu) {
        dumpInProgress = false;

        SimpleDateFormat sdf = new SimpleDateFormat(MainActivity.getStringSingle(R.string.format_YMDHMS), Locale.getDefault());
        String fileName = ecu.getMnemonic() + "-" + sdf.format(Calendar.getInstance().getTime()) + ".txt";

        try {
            dumpUri = UriHelper.createPublicDownloadUri(this, fileName, "text/plain");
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
                debug("AllDataActivity.createDump: File created via UriHelper: " + fileName);
            } else {
                debug("AllDataActivity.createDump: Failed to obtain OutputStream for dump file");
            }
        } catch (Exception e) {
            e.printStackTrace();
            debug("AllDataActivity.createDump: Error creating dump file: " + e.getMessage());
        }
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
                    MainActivity.toast(MainActivity.TOAST_NONE, R.string.default_Wait);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onDestroy() {

        // stop the query thread if still running
        if (queryThread != null)
            if (queryThread.isAlive()) {
                queryThread.tryToStop();
                try {
                    queryThread.join();
                } catch (Exception e) {
                    MainActivity.debug(e.getMessage());
                }
            }

        closeDump();

        // Reload the frame & timings
        Frames.getInstance().load();
        Fields.getInstance().load();

        // restart the poller
        if (MainActivity.device != null) {
            MainActivity.device.initConnection();
            // register application wide fields
            MainActivity.getInstance().registerApplicationFields();
        }

        super.onDestroy();
    }

}
