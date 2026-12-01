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

import android.os.Bundle;
import android.view.Menu;
import android.widget.TextView;

import mike.canze.R;
import mike.canze.actors.Field;import mike.canze.actors.Fields;
import mike.canze.actors.Message;
import mike.canze.bluetooth.BluetoothManager;
import mike.canze.actors.StoppableThread; // Potrebbe essere necessario importare StoppableThread se lo usi

public class ElmTestActivity extends CanzeActivity {

    private TextView textView;
    // Riferimento al thread di test per poterlo gestire
    private Thread testThread;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_elm_test);
        textView = findViewById(R.id.textResult);
    }

    // --- Aggiunta dei metodi onResume e onPause ---

    @Override
    protected void onResume() {
        super.onResume();
        // 1. Ferma il thread di comunicazione attuale per evitare conflitti.
        if (MainActivity.device != null) {
            MainActivity.device.stopAndJoin();
        }

        // 2. Avvia il thread di test solo ora che il canale è libero.
        //    Lo avviamo solo se non è già in esecuzione.
        if (testThread == null || !testThread.isAlive()) {
            testThread = new Thread(() -> {
                // Controlla ogni 200ms fino a un massimo di 3 secondi (15 tentativi)
                int retries = 15;
                while (!BluetoothManager.getInstance().isConnected() && retries > 0) {
                    try {
                        Thread.sleep(200);
                    } catch (InterruptedException e) {
                        return;
                    }
                    retries--;
                }

                if (!BluetoothManager.getInstance().isConnected()) {
                    // Tentativo di riconnessione rapido se scollegato
                    try {
                        BluetoothManager.getInstance().connect();
                    } catch (Exception e) {
                        // ignore
                    }
                }

                if (!BluetoothManager.getInstance().isConnected()) {
                    appendResult(MainActivity.getStringSingle(R.string.message_NoConnection));
                    return;
                }
                doTest();
            });
            testThread.start();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // 3. Quando l'attività va in pausa, ferma il thread di test se è ancora attivo.
        if (testThread != null && testThread.isAlive()) {
            // I thread generici non hanno un metodo "stop" sicuro, ma se l'utente esce,
            // la chiusura della connessione sottostante dovrebbe interromperlo.
            // Per pulizia, lo interrompiamo.
            testThread.interrupt();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 4. Al momento della distruzione, assicurati che il poller di MainActivity venga riavviato.
        //    Questo garantisce che l'app torni a funzionare normalmente.
        if (MainActivity.device != null) {
            MainActivity.device.initConnection();
        }
    }

    @Override
    protected void initListeners() {
        // Questo metodo è richiesto da CanzeActivity ma non è necessario in questa attività
    }

    private void doTest() {
        Message message;
        String backRes;
        clearResult();

        appendResult(R.string.message_SendingInit);
        if (!MainActivity.device.initDevice(1)) {
            appendResult(MainActivity.getStringSingle(R.string.message_InitFailed));
            appendResult(MainActivity.getStringSingle(R.string.message_Problem) + MainActivity.device.getLastInitProblem() + "\n");
            return;
        }
        appendResult(R.string.message_ExpectedResult);
        appendResult(R.string.message_PrepIsoTp);

        // Assicurati che i campi siano caricati
        if (Fields.getInstance().getAllFields().isEmpty()) {
            Fields.getInstance().load();
        }

        Field bySID = Fields.getInstance().getBySID("7ec.6180.56"); // EVC diagnosticVersion
        if (bySID == null && !Fields.getInstance().getAllFields().isEmpty()) {
            for (Field f : Fields.getInstance().getAllFields()) {
                if (f.getFrame() != null && f.getFrame().getResponseId() != null && f.getFrame().getResponseId().startsWith("6")) {
                    bySID = f;
                    break;
                }
            }
        }
		
        // Controlla se il thread è stato interrotto (es. l'utente ha chiuso l'activity)
        if (Thread.currentThread().isInterrupted()) return;

        if (bySID == null) {
            appendResult(R.string.message_FieldNotExists);
            return;
        }

        // Mostra la modalità CAN rilevata (11-bit vs 29-bit)
        boolean is29bit = bySID.getFrame().isExtended();
        appendResult(String.format(java.util.Locale.getDefault(), "Protocollo CAN: %s (ID: 0x%s)\n",
                is29bit ? "29 bit (Esteso / ATSP7)" : "11 bit (Standard / ATSP6)",
                bySID.getFrame().getFromIdHex()));
        message = MainActivity.device.requestFrame(bySID.getFrame());
        if (message.isError()) {
            appendResult(message.getError() + "\n");
            return;
        }
        backRes = message.getData();
        if (backRes == null || backRes.equals("")) {
            appendResult(R.string.message_ResultEmpty);
            return;
        }
        backRes = backRes.trim();
        if (backRes.startsWith(">")) {
            backRes = backRes.substring(1).trim();
        }
        if (!backRes.startsWith("62") && (!backRes.startsWith("61"))) {
            appendResult(MainActivity.getStringSingle(R.string.message_UnexpectedResult) + backRes.replace('\r', '•') + "]\n");
            return;
        }

        appendResult(R.string.message_ExpectedResult);
        appendResult("");

        if (MainActivity.altFieldsMode) {
            appendResult(R.string.message_NoFreeTesting);
            appendResult(R.string.message_DevicePassed);
            return;
        }

        appendResult(R.string.message_Stress);

        // Controlla di nuovo se il thread è stato interrotto
        if (Thread.currentThread().isInterrupted()) return;

        // --- STRESS TEST (Velocità) ---
        appendResult("Stress Test (20 richieste veloci)...\n");
        
        // Usiamo un PID semplice e veloce che esiste,
        // usiamo quello di prima: "7ec.6180.56" o equivalente
        Field simpleField = bySID;
        
        if (simpleField != null) {
            int successCount = 0;
            int totalRequests = 20; // Facciamone 20 per non bloccare troppo
            long startTime = System.currentTimeMillis();

            for (int i = 0; i < totalRequests; i++) {
                message = MainActivity.device.requestFrame(simpleField.getFrame());
                if (!message.isError() && !message.getData().isEmpty()) {
                    successCount++;
                }
            }
            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;

            appendResult("   Risposte valide: " + successCount + "/" + totalRequests + "\n");
            appendResult("   Tempo totale: " + duration + "ms\n");
            
            double msPerFrame = (double) duration / totalRequests;
            appendResult(String.format("   Media: %.0f ms/frame\n", msPerFrame));

            if (successCount == totalRequests && msPerFrame < 100) {
                 appendResult("   ESITO: OTTIMO (Veloce e stabile)\n");
            } else if (successCount > 15) {
                 appendResult("   ESITO: BUONO (Qualche ritardo)\n");
            } else {
                 appendResult("   ESITO: SCARSO (Molti errori o lento)\n");
            }
        } else {
            appendResult("   Impossibile trovare campo per stress test.\n");
        }
		appendResult(R.string.message_ExpectedResult);
        appendResult(R.string.message_DevicePassed);
    }

    // UI elements
    private void clearResult() {
        runOnUiThread(() -> textView.setText(""));
    }

    private void appendResult(String str) {
        runOnUiThread(() -> textView.append(str));
    }

    private void appendResult(int strResource) {
        runOnUiThread(() -> textView.append(MainActivity.getStringSingle(strResource)));
    }
}
