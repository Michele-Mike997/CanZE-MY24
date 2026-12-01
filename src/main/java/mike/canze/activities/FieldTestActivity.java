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
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.Locale;

import mike.canze.R;
import mike.canze.actors.Field;
import mike.canze.bluetooth.BluetoothManager;
import mike.canze.interfaces.DebugListener;
import mike.canze.interfaces.FieldListener;

public class FieldTestActivity extends CanzeActivity implements FieldListener, DebugListener {


    // ISO-TP data
    private static final String SID_1 = "77e.623025.24"; // PEBTorque ==>>> total torque, positive or negative, on the motor axle
    private static final String SID_2 = "7ec.622247.24"; // Minimum effective torque that can be requested to the electrical motor (EM) ==> this is the blue bar, negative value
    private static final String SID_3 = "7ec.62202e.24"; // Pedal
    private static final String SID_4 = "7bc.624b7d.28"; // Total Hydraulic brake wheels torque request

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fieldtest);
    }
    // --- SOLUZIONE: Aggiunta dei metodi onResume e onPause ---

    @Override
    protected void onResume() {
        super.onResume();

        new Thread(() -> {
            if (MainActivity.device != null) {
                MainActivity.device.stopAndJoin();
            }
            ensureBluetoothConnected();
            runOnUiThread(() -> {
                initListeners();
                if (MainActivity.device != null) {
                    MainActivity.device.initConnection();
                }
            });
        }).start();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // 4. Quando l'attività viene messa in pausa, ferma di nuovo la comunicazione
        //    per preparare il ritorno alla modalità normale di MainActivity.
        if (MainActivity.device != null) {
            MainActivity.device.stopAndJoin();
        }
    }

    protected void initListeners() {
        MainActivity.getInstance().setDebugListener(this);
        addField(SID_1);
        addField(SID_2);
        addField(SID_3);
        addField(SID_4);
    }

    // This is the event fired as soon as this the registered fields are
    // getting updated by the corresponding reader class.
    @Override
    public void onFieldUpdateEvent(final Field field) {
        // the update has to be done in a separate thread
        // otherwise the UI will not be repainted
        runOnUiThread(() -> {
                String fieldId = field.getSID();
                double val = field.getValue();
                TextView tv = null;
                ProgressBar pb = null;

                // get the text field
                switch (fieldId) {
                    case SID_1:
                        tv = findViewById(R.id.tv_test_1);
                        pb = findViewById(R.id.pb_test_1);
                        val *= MainActivity.reduction;
                        break;
                    case SID_2:
                        tv = findViewById(R.id.tv_test_2);
                        pb = findViewById(R.id.pb_test_2);
                        val *= MainActivity.reduction;
                        break;
                    case SID_3:
                        tv = findViewById(R.id.tv_test_3);
                        pb = findViewById(R.id.pb_test_3);
                        break;
                    case SID_4:
                        tv = findViewById(R.id.tv_test_4);
                        pb = findViewById(R.id.pb_test_4);
                        break;

                }
                // set regular new content, all exceptions handled above
                if (tv != null) {
                    tv.setText(String.format(Locale.getDefault(), "%s:%." + field.getDecimals() + "f%s\n", field.getName(), field.getValue(), field.getUnit()));
                }
                if (pb != null) {
                    pb.setProgress((int)(val));
                }


        });

    }

}