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

package mike.canze.classes;

import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import mike.canze.R;
import mike.canze.activities.AllDataActivity;
import mike.canze.activities.AuxBattTechActivity;
import mike.canze.activities.BatteryActivity;
import mike.canze.activities.BrakingActivity;
import mike.canze.activities.ChargingActivity;
import mike.canze.activities.ChargingGraphActivity;
import mike.canze.activities.ChargingHistActivity;
import mike.canze.activities.ChargingTechActivity;
import mike.canze.activities.ClimaTechActivity;
import mike.canze.activities.ConsumptionActivity;
import mike.canze.activities.DashActivity;
import mike.canze.activities.DrivingActivity;
import mike.canze.activities.DtcActivity;
import mike.canze.activities.ElmTestActivity;
import mike.canze.activities.FieldTestActivity;
import mike.canze.activities.FirmwareActivity;
import mike.canze.activities.HeatmapBatcompActivity;
import mike.canze.activities.HeatmapCellvoltageActivity;
// import mike.canze.activities.LeakCurrentsActivity;
import mike.canze.activities.MainActivity;
// import mike.canze.activities.PredictionActivity;
// import mike.canze.activities.RangeActivity;
import mike.canze.activities.ResearchActivity;
import mike.canze.activities.SpeedcontrolActivity;
import mike.canze.activities.TiresActivity;
import mike.canze.fragments.CustomFragment;

public class ActivityRegistry {

    private ArrayList<Activity> activities = new ArrayList<>();
    private ArrayList<Activity> selected = new ArrayList<>();

    private static ActivityRegistry registry = null;

    public static final int ACTIVITY_CONSUMPTION          = 0;
    public static final int ACTIVITY_CHARGING             = 1;
    public static final int ACTIVITY_BATTERY              = 2;
    public static final int ACTIVITY_DRIVING              = 3;
    public static final int ACTIVITY_CLIMATE              = 4;
    public static final int ACTIVITY_BRAKING              = 5;
    public static final int ACTIVITY_AVERAGE_SPEED        = 6;
    public static final int ACTIVITY_CHARGING_TECH        = 7;
    public static final int ACTIVITY_DTC_READOUT          = 8;
    public static final int ACTIVITY_CHARGING_GRAPHS      = 9;
    public static final int ACTIVITY_FIRMWARE             = 10;
    public static final int ACTIVITY_CHARGING_PREDICTION  = 11;
    public static final int ACTIVITY_ELM_TESTING          = 11;
    public static final int ACTIVITY_CHARGING_HISTORY     = 12;
    public static final int ACTIVITY_12_VOLT_BATT         = 13;
    public static final int ACTIVITY_LEAK_CURRENTS        = 15;
    public static final int ACTIVITY_TIRES                = 14;
    public static final int ACTIVITY_VOLTAGE_HEATMAP      = 15;
    public static final int ACTIVITY_TEMPERATURE_HEATMAP  = 16;
    public static final int ACTIVITY_RANGE                = 18;
    public static final int ACTIVITY_ALL_DATA             = 17;
    public static final int ACTIVITY_DASH                 = 18;
    public static final int ACTIVITY_RESEARCH             = 19;
    public static final int ACTIVITY_FIELD_TEST           = 20;

    public static final int[] ACTIVITIES_MAIN = {
            ACTIVITY_CONSUMPTION,
            ACTIVITY_CHARGING,
            ACTIVITY_BATTERY,
            ACTIVITY_DRIVING,
            ACTIVITY_CLIMATE,
            ACTIVITY_BRAKING,
            ACTIVITY_AVERAGE_SPEED
    };
    public static final int[] ACTIVITIES_TECHNICAL = {
            ACTIVITY_CHARGING_TECH,
            ACTIVITY_DTC_READOUT,
            ACTIVITY_CHARGING_GRAPHS,
            ACTIVITY_FIRMWARE,
            ACTIVITY_CHARGING_PREDICTION,
            ACTIVITY_ELM_TESTING,
            ACTIVITY_CHARGING_HISTORY,
            ACTIVITY_12_VOLT_BATT,
            ACTIVITY_LEAK_CURRENTS,
            ACTIVITY_TIRES,
            ACTIVITY_VOLTAGE_HEATMAP,
            ACTIVITY_TEMPERATURE_HEATMAP,
            ACTIVITY_RANGE,
            ACTIVITY_ALL_DATA
    };
    public static final int[] ACTIVITIES_EXPERIMENTAL = {
            ACTIVITY_DASH,
            ACTIVITY_RESEARCH,
            ACTIVITY_FIELD_TEST
    };

    public void loadSelection()
    {
        selected.clear();
        // avoid crash on context problem
        if (MainActivity.getInstance().getBaseContext() == null)
            return;

        SharedPreferences settings = MainActivity.getInstance().getSharedPreferences(MainActivity.PREFERENCES_FILE, 0);
        //SharedPreferences.Editor editor = settings.edit();
        for(int i = 0; i< CustomFragment.BUTTONCOUNT; i++)
        {
            int act = settings.getInt("buttonC"+i,-1);
            if(act!=-1)
            {
                selected.add(activities.get(act));
            }
        }
    }



    private ActivityRegistry()
    {
        activities.add(new Activity(ACTIVITY_CONSUMPTION, R.string.button_Consumption, R.drawable.button_consumption, ConsumptionActivity.class));
        activities.add(new Activity(ACTIVITY_CHARGING, R.string.button_Charging, R.drawable.button_charge, ChargingActivity.class));
        activities.add(new Activity(ACTIVITY_BATTERY, R.string.button_Battery, R.drawable.button_battery, BatteryActivity.class));
        activities.add(new Activity(ACTIVITY_DRIVING, R.string.button_Driving, R.drawable.button_drive, DrivingActivity.class));
        activities.add(new Activity(ACTIVITY_CLIMATE, R.string.button_Climate, R.drawable.button_climate, ClimaTechActivity.class));
        activities.add(new Activity(ACTIVITY_BRAKING, R.string.button_Braking, R.drawable.button_brake, BrakingActivity.class));
        activities.add(new Activity(ACTIVITY_AVERAGE_SPEED, R.string.button_speedcontrol, R.drawable.button_speedcam, SpeedcontrolActivity.class));
        // technical
        activities.add(new Activity(ACTIVITY_CHARGING_TECH, R.string.button_ChargingTech, R.drawable.button_charge, ChargingTechActivity.class));
        activities.add(new Activity(ACTIVITY_DTC_READOUT, R.string.button_DtcReadout, R.drawable.button_attention, DtcActivity.class));
        activities.add(new Activity(ACTIVITY_CHARGING_GRAPHS, R.string.button_ChargingGraphs, R.drawable.button_charging_graphs, ChargingGraphActivity.class));
        activities.add(new Activity(ACTIVITY_FIRMWARE, R.string.button_Firmware, R.drawable.button_firmware, FirmwareActivity.class));
        // activities.add(new Activity(ACTIVITY_CHARGING_PREDICTION, R.string.button_ChargingPrediction, R.drawable.button_prediction, PredictionActivity.class));
        activities.add(new Activity(ACTIVITY_ELM_TESTING, R.string.button_ElmTesting, R.drawable.button_elm327, ElmTestActivity.class));
        activities.add(new Activity(ACTIVITY_CHARGING_HISTORY, R.string.button_chargingHistory, R.drawable.button_charginghist, ChargingHistActivity.class));
        activities.add(new Activity(ACTIVITY_12_VOLT_BATT, R.string.button_AuxBatt, R.drawable.button_auxbat, AuxBattTechActivity.class));
        // activities.add(new Activity(ACTIVITY_LEAK_CURRENTS, R.string.button_LeakCurrents, R.drawable.button_leak, LeakCurrentsActivity.class));
        activities.add(new Activity(ACTIVITY_TIRES, R.string.button_Tires, R.drawable.button_tire, TiresActivity.class));
        activities.add(new Activity(ACTIVITY_VOLTAGE_HEATMAP, R.string.button_HeatmapVoltage, R.drawable.button_lightning, HeatmapCellvoltageActivity.class));
        activities.add(new Activity(ACTIVITY_TEMPERATURE_HEATMAP, R.string.button_HeatmapTemperature, R.drawable.button_batterytemp, HeatmapBatcompActivity.class));
        //activities.add(new Activity(ACTIVITY_RANGE, R.string.button_Range, R.drawable.button_range, RangeActivity.class));
        activities.add(new Activity(ACTIVITY_ALL_DATA, R.string.button_AllData, R.drawable.button_alldata, AllDataActivity.class));
        // experimental
        activities.add(new Activity(ACTIVITY_DASH, R.string.button_Dash, R.drawable.button_dash, DashActivity.class));
        activities.add(new Activity(ACTIVITY_RESEARCH, R.string.button_Research, R.drawable.button_microscope, ResearchActivity.class));
        activities.add(new Activity(ACTIVITY_FIELD_TEST, R.string.button_FieldTest, R.drawable.button_test, FieldTestActivity.class));

        // sort by title
        Collections.sort(activities, new Comparator<Activity>() {
            @Override
            public int compare(Activity o1, Activity o2) {
                return o1.getTitle().compareTo(o2.getTitle());
            }
        });

        loadSelection();
    }

    public static ActivityRegistry getInstance()
    {
        if(registry==null) registry = new ActivityRegistry();
        return registry;
    }

    public Activity get(int index)
    {
        if (index >= 0 && index < activities.size())
            return activities.get(index);
        return null;
    }

    public Activity getById (int id) {
        for (int i = 0; i < activities.size(); i++) {
            Activity a = activities.get (i);
            if (a.getId() == id) return a;
        }
        return null;
    }

    public Activity getByTitle (String title) {
        for (int i = 0; i < activities.size(); i++) {
            Activity a = activities.get (i);
            if (a.getTitle().equals(title)) return a;
        }
        return null;
    }

    public int size()
    {
        return activities.size();
    }

    public Activity selectedGet(int index)
    {
        if (index >= 0 && index < selected.size())
            return selected.get(index);
        return null;
    }

    public int selectedSize()
    {
        return selected.size();
    }

    public ArrayList<String> getActivities()
    {
        ArrayList<String> result = new ArrayList<>();
        for (int i = 0; i < activities.size(); i++) {
            result.add(activities.get(i).getTitle());
        }
        return result;
    }

    public ArrayList<String> getSelected()
    {
        ArrayList<String> result = new ArrayList<>();
        for (int i = 0; i < selected.size(); i++) {
            result.add(selected.get(i).getTitle());
        }
        return result;
    }

    public void addToSelected(int index)
    {
        if (index >= 0 && index < activities.size())
            selected.add(activities.get(index));
    }

    public void removeFromSelected(int index)
    {
        if (index >= 0 && index < selected.size())
        selected.remove(index);
    }

    public int getPos(Activity a)
    {
        return activities.indexOf(a);
    }

    public boolean moveSelectedUp(int index)
    {
        if(index > 0 && index < selected.size()) {
            Activity a = selected.get(index);
            selected.remove(index);
            selected.add(index - 1, a);
            return true;
        }
        return false;
    }

    public boolean moveSelectedDown(int index)
    {
        if(index >= 0 && index < selected.size()-1) {
            Activity a = selected.get(index);
            selected.remove(index);
            selected.add(index + 1, a);
            return true;
        }
        return false;
    }


}
