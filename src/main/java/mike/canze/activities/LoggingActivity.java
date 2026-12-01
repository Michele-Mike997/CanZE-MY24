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
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Spinner;

import mike.canze.R;
import mike.canze.actors.Field;
import mike.canze.actors.Fields;
import mike.canze.adapters.FieldAdapter;
import mike.canze.classes.LoggingLogger;

public class LoggingActivity extends CanzeActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_logging);

        MainActivity.debug("LoggingActivity: onCreate");

        // load logging logger
        LoggingLogger.getInstance();
        updateList();

        ArrayAdapter<Field> arrayFieldAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        final Spinner field = findViewById(R.id.field);

        if (Fields.getInstance().getAllFields().isEmpty()) {
            Fields.getInstance().load();
        }

        for (Field f : Fields.getInstance().getAllFields()) {
            if (f != null && f.getName() != null && !f.getName().trim().isEmpty() && !f.getResponseId().equals("999999")) {
                arrayFieldAdapter.add(f);
            }
        }
        field.setAdapter(arrayFieldAdapter);

        ArrayAdapter<String> arrayStringAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        final Spinner interval = findViewById(R.id.interval);
        for (int i = 5; i < 30; i += 5)
            arrayStringAdapter.add(i + " s");
        for (int i = 30; i <= 120; i += 30)
            arrayStringAdapter.add(i + " s");
        interval.setAdapter(arrayStringAdapter);

        Button addButton = findViewById(R.id.addButton);
        addButton.setOnClickListener(v -> {
            LoggingLogger loggingLogger = LoggingLogger.getInstance();

            if (field.getSelectedItem() == null || interval.getSelectedItem() == null) {
                return;
            }

            String intervalString = interval.getSelectedItem().toString().replace(" s", "").trim();
            int intervalValue = Integer.parseInt(intervalString);

            // add to logger
            loggingLogger.add((Field) field.getSelectedItem(), intervalValue);
            updateList();
        });
    }

    @Override
    protected void initListeners() {
        // Required by CanzeActivity
    }

    private void updateList() {
        ListView listView = findViewById(R.id.selectedFieldsList);
        if (listView != null) {
            FieldAdapter fieldAdapter = new FieldAdapter(this, R.layout.logger_field, LoggingLogger.getInstance().getLoggingFields());
            listView.setAdapter(fieldAdapter);
        }
    }

}
