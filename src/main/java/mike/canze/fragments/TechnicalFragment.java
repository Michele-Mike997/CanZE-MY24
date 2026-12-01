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

package mike.canze.fragments;


import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import mike.canze.R;
import mike.canze.activities.AllDataActivity;
import mike.canze.activities.AuxBattTechActivity;
import mike.canze.activities.ChargingGraphActivity;
import mike.canze.activities.ChargingHistActivity;
import mike.canze.activities.ChargingTechActivity;
import mike.canze.activities.DtcActivity;
import mike.canze.activities.ElmTestActivity;
import mike.canze.activities.FirmwareActivity;
import mike.canze.activities.HeatmapBatcompActivity;
import mike.canze.activities.HeatmapCellvoltageActivity;
import mike.canze.activities.LeakCurrentsActivity;
import mike.canze.activities.MainActivity;
import mike.canze.activities.PredictionActivity;
import mike.canze.activities.RangeActivity;
import mike.canze.activities.TiresActivity;

/**
 * A simple {@link Fragment} subclass.
 */
public class TechnicalFragment extends Fragment {

    private View view;

    public TechnicalFragment() {
        // Required empty public constructor
    }


    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        view = inflater.inflate(R.layout.fragment_technical, container, false);

        activateButton(view, R.id.buttonChargingTech, ChargingTechActivity.class);
        activateButton(view, R.id.buttonDtc, DtcActivity.class);

        activateButton(view, R.id.buttonChargingGraphs, ChargingGraphActivity.class);
        activateButton(view, R.id.buttonFirmware, FirmwareActivity.class);

        activateButton(view, R.id.buttonChargingPrediction, PredictionActivity.class);
        activateButton(view, R.id.buttonElmTest, ElmTestActivity.class);

        activateButton(view, R.id.buttonChargingHistory, ChargingHistActivity.class);
        activateButton(view, R.id.buttonAuxBatt, AuxBattTechActivity.class);


        activateButton(view, R.id.buttonLeakCurrents, LeakCurrentsActivity.class);
        activateButton(view, R.id.buttonTires, TiresActivity.class);

        activateButton(view, R.id.buttonHeatmapCellvoltage, HeatmapCellvoltageActivity.class);
        activateButton(view, R.id.buttonHeatmapBatcomp, HeatmapBatcompActivity.class);

        activateButton(view, R.id.buttonRange, RangeActivity.class);
        activateButton(view, R.id.buttonAllData, AllDataActivity.class);

        return view;
    }

    private void activateButton(View view, int buttonId, final Class<?> activityClass) {
        Button button = view.findViewById(buttonId);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!MainActivity.isSafe()) return;
                if (MainActivity.device == null) {
                    MainActivity.toast(MainActivity.TOAST_NONE, R.string.toast_AdjustSettings);
                    return;
                }
                MainActivity.getInstance().leaveBluetoothOn = true;
                Intent intent = new Intent(MainActivity.getInstance(), activityClass);
                TechnicalFragment.this.startActivityForResult(intent, MainActivity.LEAVE_BLUETOOTH_ON);
            }
        });
    }

    private void updateButtonVisibilities() {
        if (view == null) return;
        Button buttonTires = view.findViewById(R.id.buttonTires);
        Button buttonLeakCurrents = view.findViewById(R.id.buttonLeakCurrents);
        Button buttonRange = view.findViewById(R.id.buttonRange);

        if (MainActivity.isPh2()) {
            buttonTires.setVisibility(View.INVISIBLE);
            buttonTires.setEnabled(false);
        } else {
            buttonTires.setVisibility(View.VISIBLE);
            buttonTires.setEnabled(true);
        }

        if (MainActivity.isSpring24()) {
            buttonLeakCurrents.setVisibility(View.INVISIBLE);
            buttonLeakCurrents.setEnabled(false);
            buttonRange.setVisibility(View.INVISIBLE);
            buttonLeakCurrents.setEnabled(false);
        } else {
            buttonLeakCurrents.setVisibility(View.VISIBLE);
            buttonLeakCurrents.setEnabled(true);
            buttonRange.setVisibility(View.VISIBLE);
            buttonRange.setEnabled(true);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // Aggiorna la visibilità dei pulsanti ogni volta che il frammento torna in primo piano
        updateButtonVisibilities();
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        MainActivity.getInstance().onActivityResult(requestCode, resultCode, data);
    }
}
