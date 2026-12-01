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

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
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

import mike.canze.BuildConfig;
import mike.canze.R;
import mike.canze.actors.Dtcs;
import mike.canze.actors.Ecu;
import mike.canze.actors.Ecus;
import mike.canze.actors.Field;
import mike.canze.actors.Fields;
import mike.canze.actors.Frame;
import mike.canze.actors.Frames;
import mike.canze.actors.Message;
import mike.canze.actors.StoppableThread;
import mike.canze.actors.UriHelper;
import mike.canze.bluetooth.BluetoothManager;
import mike.canze.classes.Crashlytics;

import static mike.canze.activities.MainActivity.debug;


public class DtcActivity extends CanzeActivity {

    // List, or clear, DTC's. This is done on a per ECU basis

    private TextView textView;
    private BufferedWriter bufferedDumpWriter = null;
    private boolean dumpInProgress = false;
    private Uri dumpUri = null;

    private StoppableThread queryThread;
    private long ticker = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dtc);

        textView = findViewById(R.id.textResult);

        // add all ECUs to the pull down list
        ArrayAdapter<String> arrayAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        for (Ecu ecu : Ecus.getInstance().getAllEcus()) {
            if (ecu.getFromId() > 0 && ecu.getFromId() != 0x800 && ecu.getFromId() != 0x801 &&
                    (!BuildConfig.BRANCH.equals("master") || (
                            !ecu.getAliases().contains("AIRBAG") &&
                                    !ecu.getAliases().contains("ESC"))
                    ))
            {
                    arrayAdapter.add(ecu.getMnemonic()); // only list real, known, reachable ECUs
            }
        }
        // display the list
        final Spinner spinnerEcu = findViewById(R.id.ecuList);
        spinnerEcu.setAdapter(arrayAdapter);

        // bind code to button2
        final Button btnQuery = findViewById(R.id.ecuQuery);
        btnQuery.setOnClickListener(v -> doQueryEcu(Ecus.getInstance().getByMnemonic(String.valueOf(spinnerEcu.getSelectedItem()))));

        final Button btnClear = findViewById(R.id.ecuClear);
        btnClear.setOnClickListener(v -> doClearEcu(Ecus.getInstance().getByMnemonic(String.valueOf(spinnerEcu.getSelectedItem()))));

        // stop the poller
        new Thread(() -> {
            appendResult(R.string.message_PollerStopping);

            if (MainActivity.device != null) {
                // stop the poller thread
                MainActivity.device.stopAndJoin();
            }

            if (!BluetoothManager.getInstance().isConnected()) {
                appendResult(R.string.message_NoConnection);
                return;
            }
            appendResult(MainActivity.getStringSingle(R.string.message_Ready));
        }).start();
    }

    protected void initListeners() {
        // the poller is stopped. No fields will be updated
    }

    // initialize the keeplive timer
    private void testerKeepalive() {
        ticker = Calendar.getInstance().getTimeInMillis();
    }

    // check if we need to ie keep the gateway open, keep diadnostic sessions, testerpresent, etc
    private void testerKeepalive(Ecu ecu) {
		// questo blocco serviva per la ZoePh2, non è necessario sulla Spring ne sulla Spring Ph2. Mantenuto per storia modifiche

        if (!ecu.getSessionRequired() && !MainActivity.isPh2() ) return; // quit ticker if no gateway and no session

        if (Calendar.getInstance().getTimeInMillis() < ticker) return; // then, quit if no timeout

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
        appendResult(MainActivity.getStringSingle(R.string.message_StartTestSession) + " (testerInit)\n");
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
                    appendResult("Start Diag Session, unexpected result [" + backRes + "]\n");
                }
            } else {
                appendResult("Start Diag Session, error result [" + message.getError() + "]\n");
            }
        } else {
            appendResult(R.string.message_NoTestSessionField);
        }
        return false;
    }

    private void doQueryEcu(final Ecu ecu) {

        clearResult();

        if (ecu == null) {
            appendResult("No ECU selected\n");
            return;
        }

        appendResult("Query " + ecu.getName() + " (renault ID:" + ecu.getRenaultId() + ")\n");

        // here initialize this particular ECU diagnostics fields
        try {
            Frames.getInstance().load (ecu);
            Fields.getInstance().load(MainActivity.getAssetPrefix() + ecu.getMnemonic() + "_Fields.csv");
            Dtcs.getInstance().load(MainActivity.getAssetPrefix() + ecu.getMnemonic() + "_Dtcs.csv", MainActivity.getAssetPrefix() + ecu.getMnemonic() + "_Tests.csv");
        } catch (Exception e) {
            appendResult(R.string.message_NoEcuDefinition);
            // Reload the default frame & timings
            Frames.getInstance().load();
            Fields.getInstance().load();
            // Don't care about DTC's and tests
        }

        // re-initialize the device
        appendResult(R.string.message_SendingInit);

        // try to stop previous thread
        if (queryThread != null)
            if (queryThread.isAlive()) {
                queryThread.tryToStop();
                try {
                    queryThread.join();
                } catch (Exception e) {
                    Crashlytics.logException(e);
                    MainActivity.debug(e.getMessage());
                }
            }

        queryThread = new StoppableThread(() -> {

            Field field;
            String filter;
            Message message;
            String backRes;

            if (MainActivity.device == null) {
                appendResult(R.string.message_NoConnection);
                return;
            }

            if (!MainActivity.device.initDevice(1)) {
                appendResult(R.string.message_InitFailed);
                return;
            }

            createDump(ecu);
            try {
                // still trying desperately to get to the BCB!
                if (!testerInit(ecu)) {
                    appendResult(R.string.message_InitFailed);
                    return;
                }

                // get the from ID from the selected ECU
                filter = Integer.toHexString(ecu.getFromId());

                boolean onePrinted = false;
                for (String getDtc : ecu.getGetDtcs().split(";")) {
                    testerKeepalive(ecu);
                    // compile the field query and get the Field object
                    appendResult(MainActivity.getStringSingle(R.string.message_GetDtcs) + getDtc + "]\n");
                    field = Fields.getInstance().getBySID(filter + "." + getDtc + ".16"); // get DTC
                    if (field != null) {
                        // query the Field
                        message = MainActivity.device.requestFrame(field.getFrame());
                        if (!message.isError()) {
                            // check the response
                            backRes = message.getData();
                            if (backRes.startsWith("59")) {

                                // loop trough all DTC's
                                // format of the message is
                                // blocks of 4 bytes
                                //   first 2 bytes is the DTC
                                //     first nibble of DTC is th P0 etc encoding, but we are nit using that
                                //   next byte is the test that triggered the DTC
                                //   next byte contains the flags
                                // All decoding is done in the Dtcs class
                                for (int i = 6; i < backRes.length() - 7; i += 8) {
                                    // see if we need to stop right now
                                    if (((StoppableThread) Thread.currentThread()).isStopped())
                                        break;

                                    try {
                                        int flags = Integer.parseInt(backRes.substring(i + 6, i + 8), 16);
                                        // exclude 50 / 10 as it means something like "I have this DTC code, but I have never tested it"
                                        if (flags != 0x50 && flags != 0x10) {
                                            onePrinted = true;
                                            appendResult(
                                                    "\n*** DTC" + backRes.substring(i, i + 6) + " (" + Dtcs.getInstance().getDisplayCodeById(backRes.substring(i, i + 6)) + ") ***\n"
                                                            + Dtcs.getInstance().getDescriptionById(backRes.substring(i, i + 6))
                                                            + "\nFlags:" + Dtcs.getInstance().getFlagDescription(flags)
                                            );
                                        }
                                    } catch (Exception e) {
                                        onePrinted = true;
                                        appendResult(
                                                "\n*** DTC uninterpretable;" + backRes.substring(i, i + 8) + ") ***\n"
                                                        + e.getMessage()
                                        );
                                    }
                                }

                            } else {
                                appendResult(MainActivity.getStringSingle(R.string.message_UnexpectedResult) + backRes + "]\n");
                            }

                        } else {
                            appendResult(MainActivity.getStringSingle(R.string.message_UnexpectedResult) + message.getError() + "]\n");
                        }

                    } else {
                        appendResult(R.string.message_NoGetDtcsField);
                    }


                }
                if (!onePrinted) appendResult(R.string.message_NoActiveDtcs);
            } finally {
                closeDump();
            }
        });
        queryThread.start();
    }

    private void doClearEcu(final Ecu ecu) {

        clearResult();

        if (ecu == null) {
            appendResult("No ECU selected\n");
            return;
        }

        appendResult(MainActivity.getStringSingle(R.string.message_clear) + ecu.getName() + " (renault ID:" + ecu.getRenaultId() + ")\n");

        // here initialize this particular ECU diagnostics fields
        try {
            Frames.getInstance().load (ecu);
            Fields.getInstance().load (MainActivity.getAssetPrefix() + ecu.getMnemonic() + "_Fields.csv");
        } catch (Exception e) {
            appendResult(R.string.message_NoEcuDefinition);
            // Reload the default frame & timings
            Frames.getInstance().load();
            Fields.getInstance().load();
            // Don't care about DTC's and tests
        }

        // re-initialize the device
        appendResult(R.string.message_SendingInit);

        // try to stop previous thread
        if (queryThread != null)
            if (queryThread.isAlive()) {
                queryThread.tryToStop();
                try {
                    queryThread.join();
                } catch (Exception e) {
                    MainActivity.debug(e.getMessage());
                }
            }

        queryThread = new StoppableThread(() -> {

            Field field;
            Frame frame;
            String filter;

            // get the from ID from the selected ECU
            filter = Integer.toHexString(ecu.getFromId());


            // compile the field query and get the Field object
            field = Fields.getInstance().getBySID(filter + ".54ffffff.0"); // get DTC Clear
            if (field == null) {
                appendResult(R.string.message_NoClearDtcField);
                return;
            }
            frame = field.getFrame();

            // re-initialize the device
            appendResult(R.string.message_SendingInit);
            if (!MainActivity.device.initDevice(1)) {
                appendResult(R.string.message_InitFailed);
                return;
            }

            testerInit(ecu);
            testerKeepalive();

            // query the Field
            Message message = MainActivity.device.requestFrame(frame);
            if (message.isError()) {
                appendResult(message.getError());
                return;
            }

            String backRes = message.getData();
            // check the response
            if (!backRes.startsWith("54")) {
                appendResult(MainActivity.getStringSingle(R.string.message_UnexpectedResult) + backRes + "]\n");
                return;
            }

            appendResult(R.string.message_ClearSuccessful);
        });
        queryThread.start();
    }

    // Ensure all UI updates are done on the UiThread
    private void clearResult() {
        runOnUiThread(() -> textView.setText(""));
    }

    private void appendResult(final String str) {
        if (dumpInProgress) log(str);
        runOnUiThread(() -> textView.append(str));
    }

    private void appendResult(int strResource) {
        String localStr = MainActivity.getStringSingle(strResource);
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
        String fileName = ecu.getMnemonic() + " DTCs -" + sdf.format(Calendar.getInstance().getTime()) + ".txt";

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
                debug("DtcActivity.createDump: File created via UriHelper: " + fileName);
            } else {
                debug("DtcActivity.createDump: Failed to obtain OutputStream for dump file");
            }
        } catch (Exception e) {
            e.printStackTrace();
            debug("DtcActivity.createDump: Error creating dump file: " + e.getMessage());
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
                    MainActivity.toast(MainActivity.TOAST_NONE, R.string.message_DumpDone);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // UI elements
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
