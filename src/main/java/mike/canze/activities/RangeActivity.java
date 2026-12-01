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

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.Locale;

import mike.canze.R;
import mike.canze.classes.Sid;
import mike.canze.actors.Field;
import mike.canze.interfaces.DebugListener;
import mike.canze.interfaces.FieldListener;

public class RangeActivity extends CanzeActivity implements FieldListener, DebugListener {

    private double distance = 0;
    private double range = 0;
    private double rangeWorst = 0;
    private double rangeBest = 0;
    private double energy = 0;
    private double consumption = 1;
    private double consumptionWorst = 1;
    private double consumptionBest = 1;

    private double loss = 0.1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_range);

        SharedPreferences settings = getSharedPreferences(MainActivity.PREFERENCES_FILE, 0);
        loss = settings.getInt("loss", 10) / 100.0;
        MainActivity.debug("LOSS (load): " + loss);

        SeekBar seekBar = findViewById(R.id.seekBar);
        seekBar.setProgress((int) (loss * 100) + 50);
        updateSeekBar(seekBar);

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateSeekBar(seekBar);
                // save value
                SharedPreferences settings = getSharedPreferences(MainActivity.PREFERENCES_FILE, 0);
                SharedPreferences.Editor editor = settings.edit();
                editor.putInt("loss", (int) (loss * 100));
                editor.apply();
                MainActivity.debug("LOSS (save): " + loss);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                updateSeekBar(seekBar);
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                updateSeekBar(seekBar);
            }
        });
    }

    protected void initListeners() {
        MainActivity.getInstance().setDebugListener(this);
        addField(MainActivity.isSpring24() ? Sid.RangeCalcolated : Sid.RangeEstimate, 5000);
        addField(Sid.AvailableEnergy, 2000);
        addField(Sid.AverageConsumption, 2000);
        addField(Sid.WorstAverageConsumption, 8000);
        addField(Sid.BestAverageConsumption, 8000);
    }

    private void updateSeekBar(SeekBar seekBar) {
        int progressPosition = seekBar.getProgress();
        loss = (progressPosition - 50) / 100.;
        ((TextView) findViewById(R.id.lossView)).setText(String.format(Locale.getDefault(), "%d%%", progressPosition - 50));
        updateRange();
    }

    private void updateRange() {
        TextView tv;
        tv = findViewById(R.id.canzeRange);
        if (tv != null)
            tv.setText(String.format(Locale.getDefault(), "%.1f - %.1f - %.1f", rangeWorst, range * (1 - loss), rangeBest));
    }

    public void onFieldUpdateEvent(final Field field) {
        // the update has to be done in a separate thread
        // otherwise the UI will not be repainted
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                String fieldId = field.getSID();
                // ProgressBar pb;
                TextView tv;

                switch (fieldId) {
                    case Sid.RangeEstimate:
                    case Sid.RangeCalcolated:
                        distance = field.getValue();
                        tv = findViewById(R.id.carRange);
                        if (tv != null)
                            tv.setText(String.format(Locale.getDefault(), "%.1f", distance));
                        break;
                    case Sid.AvailableEnergy:
                        energy = field.getValue();
                        range = energy / consumption * 100;
                        rangeWorst = energy / consumptionWorst * 100;
                        rangeBest = energy / consumptionBest * 100;
                        updateRange();
                        break;
                    case Sid.AverageConsumption:
                        consumption = field.getValue();
                        range = energy / consumption * 100;
                        updateRange();
                        break;
                    case Sid.WorstAverageConsumption:
                        consumptionWorst = field.getValue();
                        rangeWorst = energy / consumptionWorst * 100;
                        updateRange();
                        break;
                    case Sid.BestAverageConsumption:
                        consumptionBest = field.getValue();
                        rangeBest = energy / consumptionBest * 100;
                        updateRange();
                        break;
                }
            }
        });

    }
}
