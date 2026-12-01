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
import android.text.Html;
import android.text.method.LinkMovementMethod;
//import android.view.Menu;
import android.widget.TextView;

//import java.util.Locale;

import mike.canze.R;
import mike.canze.classes.Sid;
import mike.canze.actors.Field;
import mike.canze.interfaces.DebugListener;

public class BatteryActivity extends CanzeActivity implements DebugListener {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_battery);
    }

    protected void initListeners () {
        MainActivity.getInstance().setDebugListener(this);
        addField(Sid.BatterySerial, 6000);
        addField(Sid.VehicleSerial, 6000);
    }

    /********************************/

    @Override
    public void onFieldUpdateEvent(final Field field) {
        // the update has to be done in a separate thread
        // otherwise the UI will not be repainted
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                TextView tv;

                switch (field.getSID()) {
                    case Sid.BatterySerial:
                        tv = findViewById(R.id.textBatterySerial);
                        if (tv != null && field.getStringValue() != null) {
                            String rawSerial = field.getStringValue();
                            // 1. Rimuove spazi iniziali e finali - Rimuove eventuali caratteri nulli (\0) in coda
                            // 2. Rimuove eventuali 'F' finali di padding
                            String cleanBSerial = rawSerial.trim()
                                    .replaceAll("\\x00+$", "")
                                    .replaceAll("F+$", "");

                            tv.setText("Batt.Id.Nr.: " + cleanBSerial);
                            break;
                        }
                    case Sid.VehicleSerial:
                        tv = findViewById(R.id.textVehicleSerial);
                        if (tv != null && field.getStringValue() != null) {
                            String rawSerial = field.getStringValue();
                            String cleanVSerial = rawSerial.trim()
                                    .replaceAll("\\x00+$", "")
                                    .replaceAll("F+$", "");

                            tv.setText("Vehicle Id.Nr.: " + cleanVSerial);
                            break;
                        }

                }
            }
        });
    }

}
