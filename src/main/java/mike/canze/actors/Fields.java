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

package mike.canze.actors;

import android.content.Context;
import android.content.res.AssetManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;

import com.google.firebase.crashlytics.FirebaseCrashlytics;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Calendar;

import mike.canze.R;
import mike.canze.activities.MainActivity;
import mike.canze.classes.Crashlytics;
import mike.canze.classes.FieldLogger;
import mike.canze.classes.Sid;
import mike.canze.database.CanzeDataSource;
import mike.canze.interfaces.VirtualFieldAction;

public class Fields {

    private static final int FIELD_SID = 0; // to be stated in HEX, no leading 0x
    private static final int FIELD_ID = 1; // to be stated in HEX, no leading 0x
    private static final int FIELD_FROM = 2; // decimal
    private static final int FIELD_TO = 3; // decimal
    private static final int FIELD_RESOLUTION = 4; // double
    private static final int FIELD_OFFSET = 5; // double
    private static final int FIELD_DECIMALS = 6; // decimal
    private static final int FIELD_UNIT = 7;
    private static final int FIELD_REQUEST_ID = 8; // to be stated in HEX, no leading 0x
    private static final int FIELD_RESPONSE_ID = 9; // to be stated in HEX, no leading 0x
    private static final int FIELD_OPTIONS = 10; // to be stated in HEX, no leading 0x
    private static final int FIELD_NAME = 11; // can be displayed/saved. Now only used for Diag ISO-TP
    private static final int FIELD_LIST = 12; // same

    private final ArrayList<Field> fields = new ArrayList<>();
    private final HashMap<String, Field> fieldsBySid = new HashMap<>();

    private static Fields instance = null;
    private double runningUsage = 0;

    //    private double RangeCalc = 0;
    private double realRangeReference = Double.NaN;
    private double realRangeReference2 = Double.NaN;
    private static long start = Calendar.getInstance().getTimeInMillis();

    private LocationManager locationManager;
    private LocationListener locationListener;


    // private constructor to force use of getInstance()
    private Fields() {
    }

    // singleton pattern
    public static synchronized Fields getInstance() {
        if (instance == null) {
            instance = new Fields();
        }
        return instance;
    }

    private void addVirtualFields() {
            addVirtualFieldUsage();
            addVirtualFieldFrictionTorque();
            addVirtualFieldConsumption();
            addVirtualFieldDcPowerIn();
            addVirtualFieldUsageLpf();
            addVirtualFieldHeaterSetpoint();
            addVirtualFieldRealRange();
            addVirtualFieldRealDelta();
            addVirtualFieldRealDeltaNoReset();
            addVirtualFieldDcPowerOut();
            addVirtualFieldElecBrakeTorque();
            addVirtualFieldTotalPositiveTorque();
            addVirtualFieldTotalNegativeTorque();
            addVirtualFieldPilotAmp();
            addVirtualFieldGps();
            addVirtualFieldRangeCalcolated();
    }

    private void addVirtualField(String id) {
        switch (id) {
            case "6100": addVirtualFieldUsage();                break;
            case "6101": addVirtualFieldFrictionTorque();       break;
            case "6102": addVirtualFieldConsumption();         break;
            case "6103": addVirtualFieldDcPowerIn();            break;
            case "6104": addVirtualFieldUsageLpf();             break;
            case "6105": addVirtualFieldHeaterSetpoint();       break;
            case "6106": addVirtualFieldRealRange();            break;
            case "6107": addVirtualFieldRealDelta();            break;
            case "6108": addVirtualFieldRealDeltaNoReset();     break;
            case "6109": addVirtualFieldDcPowerOut();           break;
            case "610a": addVirtualFieldElecBrakeTorque();      break;
            case "610b": addVirtualFieldTotalPositiveTorque();  break;
            case "610c": addVirtualFieldTotalNegativeTorque();  break;
            case "610d": addVirtualFieldPilotAmp();             break;
            case "610e": addVirtualFieldGps();                  break;
            case "610f": addVirtualFieldRangeCalcolated();      break;
        }
    }

        private void addVirtualFieldUsage() {
        // It would be easier use SID_Consumption = "1fd.48" (dash kWh) instead of V*A
        addVirtualFieldCommon("6100", "kWh/100km", Sid.TractionBatteryVoltage + ";" + Sid.TractionBatteryCurrent + ";" + Sid.RealSpeed, dependantFields -> {
            // get real speed
            Field privateField;
            if ((privateField = dependantFields.get(Sid.RealSpeed)) == null) return Double.NaN;
            double realSpeed = privateField.getValue();
            if (realSpeed < 0 || realSpeed > 150) return Double.NaN;
            if (realSpeed < 5) return 0;
            // get voltage
            if ((privateField = dependantFields.get(Sid.TractionBatteryVoltage)) == null) return Double.NaN;
            double dcVolt = privateField.getValue();
            // get current
            if ((privateField = dependantFields.get(Sid.TractionBatteryCurrent)) == null) return Double.NaN;
            double dcCur = privateField.getValue();
            if (dcVolt < 300 || dcVolt > 450 || dcCur < -200 || dcCur > 100) return Double.NaN;
            // power in kW
            double dcPwr = dcVolt * dcCur / 1000.0;
            double usage = -(Math.round(1000.0 * dcPwr / realSpeed) / 10.0);
            if (usage < -150) return -150;
            else if (usage > 150) return 150;
            else return usage;
        });
    }

    private void addVirtualFieldFrictionTorque() {
        if (MainActivity.altFieldsMode || MainActivity.isPh2() || MainActivity.isSpring24())  {
            addVirtualFieldCommon("6101", "Nm", Sid.HydraulicTorqueRequest, dependantFields -> {
                Field privateField;
                if ((privateField = dependantFields.get(Sid.HydraulicTorqueRequest)) == null)
                    return Double.NaN;
                return -privateField.getValue();
            });

        } else {
            addVirtualFieldCommon("6101", "Nm", Sid.DriverBrakeWheel_Torque_Request + ";" + Sid.ElecBrakeWheelsTorqueApplied + ";" + Sid.Coasting_Torque, dependantFields -> {
                Field privateField;
                if ((privateField = dependantFields.get(Sid.DriverBrakeWheel_Torque_Request)) == null)
                    return Double.NaN;
                double requestedTorque = privateField.getValue();
                if ((privateField = dependantFields.get(Sid.ElecBrakeWheelsTorqueApplied)) == null)
                    return Double.NaN;
                double electricTorque = privateField.getValue();
                if ((privateField = dependantFields.get(Sid.Coasting_Torque)) == null)
                    return Double.NaN;
                double coastingTorque = privateField.getValue();

                return requestedTorque - electricTorque - coastingTorque;
            });
        }
    }

    private void addVirtualFieldConsumption() {
        // positive = charging, negative = discharging. Unusable for consumption graphs
        addVirtualFieldCommon("6102",2, "kWh/100km", Sid.Total_km + ";" + Sid.Total_Regen_kWh + ";" + Sid.CumulatedEnergy, dependantFields -> {
            Field privateField;
            if ((privateField = dependantFields.get(Sid.Total_km)) == null) return Double.NaN;
            double total_km = privateField.getValue();
            if ((privateField = dependantFields.get(Sid.Total_Regen_kWh)) == null) return Double.NaN;
            double total_regen = privateField.getValue();
            if ((privateField = dependantFields.get(Sid.CumulatedEnergy)) == null) return Double.NaN;
            double cumulated = privateField.getValue();
            return (((cumulated - total_regen) / total_km) * 100);
        });
    }

    private void addVirtualFieldDcPowerIn() {
        // positive = charging, negative = discharging. Unusable for consumption graphs
        addVirtualFieldCommon("6103", "kW", Sid.TractionBatteryVoltage + ";" + Sid.TractionBatteryCurrent, dependantFields -> {
            Field privateField;
            if ((privateField = dependantFields.get(Sid.TractionBatteryVoltage)) == null) return Double.NaN;
            double voltage = privateField.getValue();
            if ((privateField = dependantFields.get(Sid.TractionBatteryCurrent)) == null) return Double.NaN;
            return ((voltage * privateField.getValue()) / 1000);
        });
    }

    private void addVirtualFieldUsageLpf() {
        final String SID_VirtualUsage = "800.6100.24";
        addVirtualFieldCommon("6104", "kWh/100km", SID_VirtualUsage, dependantFields -> {
            Field privateField;
            if ((privateField = dependantFields.get(SID_VirtualUsage)) == null) return Double.NaN;
            double value = privateField.getValue();
            if (!Double.isNaN(value)) {
                long now = Calendar.getInstance().getTimeInMillis();
                long since = now - start;
                if (since > 1000) since = 1000; // use a maximum of 1 second
                start = now;

                double factor = since * 0.00005; // 0.05 per second
                runningUsage = runningUsage * (1 - factor) + value * factor;
            }
            return runningUsage;
        });
    }

    private void addVirtualFieldHeaterSetpoint() {
        if (MainActivity.isPh2()) {
            addVirtualFieldCommon("6105", 1, "°C", Sid.OH_ClimTempDisplay, dependantFields -> {
                Field privateField;
                if ((privateField = dependantFields.get(Sid.OH_ClimTempDisplay)) == null) return Double.NaN;
                double value = privateField.getValue();
                if (value == 0) {
                    return Double.NaN;
                } else if (value == 4) {
                    return -10.0;
                } else if (value == 5) {
                    return 40.0;
                }
                return value;
            });
        } else if (MainActivity.altFieldsMode) {
            addVirtualFieldCommon("6105", "°C", Sid.OH_ClimTempDisplay, dependantFields -> {
                Field privateField;
                if ((privateField = dependantFields.get(Sid.OH_ClimTempDisplay)) == null) return Double.NaN;
                double value = privateField.getValue() / 2;
                if (value == 0) {
                    return Double.NaN;
                } else if (value == 4) {
                    return -10.0;
                } else if (value == 5) {
                    return 40.0;
                }
                return value;
            });
        } else {
            addVirtualFieldCommon("6105", "°C", Sid.HeaterSetpoint, dependantFields -> {
                Field privateField;
                if ((privateField = dependantFields.get(Sid.HeaterSetpoint)) == null) return Double.NaN;
                double value = privateField.getValue();
                if (value == 0) {
                    return Double.NaN;
                } else if (value == 4) {
                    return -10.0;
                } else if (value == 5) {
                    return 40.0;
                }
                return value;
            });

        }
    }

    private void addVirtualFieldRealRange() {
        if (Double.isNaN(realRangeReference))
            realRangeReference = CanzeDataSource.getInstance().getLast(Sid.RangeEstimate);
        addVirtualFieldCommon("6106", "km", Sid.EVC_Odometer + ";" + Sid.RangeEstimate, dependantFields -> {
            Field privateField;
            if ((privateField = dependantFields.get(Sid.EVC_Odometer)) == null) return Double.NaN;
            double odo = privateField.getValue();
            if ((privateField = dependantFields.get(Sid.RangeEstimate)) == null) return Double.NaN;
            double gom = privateField.getValue();

            // timestamp of last inserted dot in MILLISECONDS
            long lastInsertedTime = CanzeDataSource.getInstance().getLastTime(Sid.RangeEstimate);
            if (    // timeout of 15 minutes
                    (Calendar.getInstance().getTimeInMillis() - lastInsertedTime > 15 * 60 * 1000)
                            ||
                            Double.isNaN(realRangeReference)
            ) {

                if (!Double.isNaN(gom) && !Double.isNaN(odo)) {
                    realRangeReference = odo + gom;
                    realRangeReference2 = odo + gom;
                }
            }

            if (Double.isNaN(realRangeReference)) {
                return Double.NaN;
            }
            return realRangeReference - odo;
        });
    }

    private void addVirtualFieldRealDelta() {
        // get last value for realRange from internal database
        if (Double.isNaN(realRangeReference)) {
            realRangeReference = CanzeDataSource.getInstance().getLast(Sid.RangeEstimate);
        }
        addVirtualFieldCommon("6107", "km", Sid.EVC_Odometer + ";" + Sid.RangeEstimate, dependantFields -> {
            Field privateField;
            if ((privateField = dependantFields.get(Sid.EVC_Odometer)) == null) return Double.NaN;
            double odo = privateField.getValue();
            if ((privateField = dependantFields.get(Sid.RangeEstimate)) == null) return Double.NaN;
            double gom = privateField.getValue();
            // timestamp of last inserted dot in MILLISECONDS
            long lastInsertedTime = CanzeDataSource.getInstance().getLastTime(Sid.RangeEstimate);
            if (    // timeout of 15 minutes
                    (Calendar.getInstance().getTimeInMillis() - lastInsertedTime > 15 * 60 * 1000)
                            ||
                            Double.isNaN(realRangeReference)
            ) {
                if (!Double.isNaN(gom) && !Double.isNaN(odo)) {
                    realRangeReference = odo + gom;
                }
            }
            if (Double.isNaN(realRangeReference)) {
                return Double.NaN;
            }
            double delta = realRangeReference - odo - gom;
            if (delta > 12.0 || delta < -12.0) {
                realRangeReference = odo + gom;
                delta = 0.0;
            }
            return delta;
        });
    }

    private void addVirtualFieldRealDeltaNoReset() {
        // get last value for realRange from internal database
        if (Double.isNaN(realRangeReference2)) {
            realRangeReference2 = CanzeDataSource.getInstance().getLast(Sid.RangeEstimate);
        }
        addVirtualFieldCommon("6108", "km", Sid.EVC_Odometer + ";" + Sid.RangeEstimate, dependantFields -> {
            Field privateField;
            if ((privateField = dependantFields.get(Sid.EVC_Odometer)) == null) return Double.NaN;
            double odo = privateField.getValue();
            if ((privateField = dependantFields.get(Sid.RangeEstimate)) == null) return Double.NaN;
            double gom = privateField.getValue();
            //MainActivity.debug("realRange ODO: "+odo);
            //MainActivity.debug("realRange GOM: "+gom);
            // timestamp of last inserted dot in MILLISECONDS
            long lastInsertedTime = CanzeDataSource.getInstance().getLastTime(Sid.RangeEstimate);
            if (    // timeout of 15 minutes
                    (Calendar.getInstance().getTimeInMillis() - lastInsertedTime > 15 * 60 * 1000)
                            ||
                            Double.isNaN(realRangeReference2)
            ) {
                if (!Double.isNaN(gom) && !Double.isNaN(odo)) {
                    realRangeReference2 = odo + gom;
                }
            }
            if (Double.isNaN(realRangeReference2)) {
                return Double.NaN;
            }
            double delta = realRangeReference2 - odo - gom;
            if (delta > 500.0 || delta < -500.0) {
                realRangeReference2 = odo + gom;
                delta = 0.0;
            }
            return delta;
        });
    }

    private void addVirtualFieldDcPowerOut() {
        // positive = discharging, negative = charging. Unusable for charging graphs
        addVirtualFieldCommon("6109", "kW", Sid.TractionBatteryVoltage + ";" + Sid.TractionBatteryCurrent, dependantFields -> {
            Field privateField;
            if ((privateField = dependantFields.get(Sid.TractionBatteryVoltage)) == null) return Double.NaN;
            double voltage = privateField.getValue();
            if ((privateField = dependantFields.get(Sid.TractionBatteryCurrent)) == null) return Double.NaN;
            return ((voltage * privateField.getValue())/ -1000.0);
        });
    }


    private void addVirtualFieldElecBrakeTorque() {
        if (MainActivity.altFieldsMode || MainActivity.isPh2() || MainActivity.isSpring24())  {
            addVirtualFieldCommon("610a", "Nm", Sid.PEBTorque, dependantFields -> {
                Field privateField;
                if ((privateField = dependantFields.get(Sid.PEBTorque)) == null)
                    return Double.NaN;
                double electricTorque = privateField.getValue() * MainActivity.reduction;
                return electricTorque <= 0 ? -electricTorque : 0;
            });
        } else {
            addVirtualFieldCommon("610a", "Nm", Sid.ElecBrakeWheelsTorqueApplied + ";" + Sid.Coasting_Torque, dependantFields -> {
                Field privateField;
                if ((privateField = dependantFields.get(Sid.ElecBrakeWheelsTorqueApplied)) == null)
                    return Double.NaN;
                double electricTorque = privateField.getValue();
                if ((privateField = dependantFields.get(Sid.Coasting_Torque)) == null)
                    return Double.NaN;
                return electricTorque + (privateField.getValue() * MainActivity.reduction);
            });
        }
    }

    private void addVirtualFieldTotalPositiveTorque() {
        if (MainActivity.altFieldsMode || MainActivity.isPh2() || MainActivity.isSpring24())  {
            addVirtualFieldCommon("610b", "Nm", Sid.PEBTorque, dependantFields -> {
                Field privateField;
                if ((privateField = dependantFields.get(Sid.PEBTorque)) == null)
                    return Double.NaN;
                double pebTorque = privateField.getValue();
                return pebTorque >= 0 ? pebTorque * MainActivity.reduction : 0;
            });
        } else
            addVirtualFieldCommon("610b", "Nm", Sid.MeanEffectiveTorque, dependantFields -> {
                Field privateField;
                if ((privateField = dependantFields.get(Sid.MeanEffectiveTorque)) == null)
                    return Double.NaN;
                return privateField.getValue() * MainActivity.reduction;
            });
    }

    private void addVirtualFieldTotalNegativeTorque() {
        if (MainActivity.altFieldsMode || MainActivity.isPh2() || MainActivity.isSpring24())  {
            addVirtualFieldCommon("610c", "Nm", Sid.PEBTorque + ";" + Sid.HydraulicTorqueRequest, dependantFields -> {
                Field privateField;
                if ((privateField = dependantFields.get(Sid.HydraulicTorqueRequest)) == null)
                    return Double.NaN;
                double hydraulicTorqueRequest = privateField.getValue();
                if ((privateField = dependantFields.get(Sid.PEBTorque)) == null)
                    return Double.NaN;
                double pebTorque = privateField.getValue();
                return pebTorque <= 0 ? -hydraulicTorqueRequest - pebTorque * MainActivity.reduction : -hydraulicTorqueRequest;
            });
        } else if (MainActivity.isSpring()) {
            addVirtualFieldCommon("610c", "Nm", Sid.PEBTorque + ";" + Sid.MeanEffectiveTorque, dependantFields -> {
                Field privateField;
                if ((privateField = dependantFields.get(Sid.PEBTorque)) == null)
                    return Double.NaN;
                double PEBTorque = privateField.getValue();
                if ((privateField = dependantFields.get(Sid.MeanEffectiveTorque)) == null)
                    return Double.NaN;
                double MeanEffectiveTorque = privateField.getValue();
                return PEBTorque <= 0 ? -MeanEffectiveTorque - (PEBTorque * MainActivity.reduction) : -MeanEffectiveTorque;
            });
        } else {
            addVirtualFieldCommon("610c", "Nm", Sid.DriverBrakeWheel_Torque_Request, dependantFields -> {
                Field privateField;
                if ((privateField = dependantFields.get(Sid.DriverBrakeWheel_Torque_Request)) == null)
                    return Double.NaN;
                double DriverBrakeWheel_Torque_Request = privateField.getValue();
                double Coasting_Torque = privateField.getValue() * MainActivity.reduction;
                return DriverBrakeWheel_Torque_Request + Coasting_Torque;
            });
        }
    }

    private void addVirtualFieldPilotAmp() {
        if (MainActivity.altFieldsMode || MainActivity.isPh2() || MainActivity.isSpring24() ) {
            addVirtualFieldCommon("610d", "A", Sid.ACPilotDutyCycle, dependantFields -> {
                Field privateField;
                if ((privateField = dependantFields.get(Sid.ACPilotDutyCycle)) == null)
                    return Double.NaN;
                double dutyCycle = privateField.getValue();
                return dutyCycle < 80.0 ? dutyCycle * 0.6 : (dutyCycle - 64.0) * 2.5;
            });

        } else {
            addVirtualFieldCommon("610d", "A", Sid.ACPilotAmps, dependantFields -> {
                Field privateField;
                if ((privateField = dependantFields.get(Sid.ACPilotAmps)) == null)
                    return Double.NaN;
                return privateField.getValue();
            });
        }
    }

    private void addVirtualFieldGps() {
        if (locationManager == null) {
            locationManager = (LocationManager) MainActivity.getInstance().getBaseContext().getSystemService(Context.LOCATION_SERVICE);
            locationListener = new MyLocationListener();
        }
        Field gpsField = getBySID("800.610e.24");
        if (gpsField == null) {
            Frame frame = Frames.getInstance().getById(0x800);
            gpsField = new Field("", frame, (short) 24, (short) 31, 1, 0, 0, "coord", "610e", (short) 0xaff, "GPS", "");
            add(gpsField);
        }
    }

    private void addVirtualFieldRangeCalcolated() {
        // Calcolo autonomia
        addVirtualFieldCommon("610f", "km", Sid.AvailableEnergy + ";" + Sid.Consumption , dependantFields -> {
            Field privateField;
            if ((privateField = dependantFields.get(Sid.AvailableEnergy)) == null) return Double.NaN;
            double avail_kW = privateField.getValue();
            if ((privateField = dependantFields.get(Sid.Consumption)) == null) return Double.NaN;
            double Consumption = privateField.getValue();
            return ((avail_kW / Consumption) * 100) ;
        });
    }
    private class MyLocationListener implements LocationListener {
        /*---------- Listener class to get coordinates ------------- */
        // https://stackoverflow.com/questions/1513485/how-do-i-get-the-current-gps-location-programmatically-in-android

        @Override
        public void onLocationChanged(Location loc) {
            Field gpsField = getBySID("800.610e.24");
            if (gpsField != null) {
                gpsField.setValue(String.format(Locale.US, "%.6f/%.6f/%.1f", loc.getLatitude(), loc.getLongitude(), loc.getAltitude()));
                if (MainActivity.fieldLogMode)
                    FieldLogger.getInstance().log(gpsField.getDebugValue());
            }
        }

        @Override
        public void onProviderDisabled(String provider) {}

        @Override
        public void onProviderEnabled(String provider) {}

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {}
    }
 

    private void virtualFieldPropelGps (boolean startStop) {
        if (locationManager == null) return;
        // yes I know, this is the brute force approach...
        try {
            if (startStop) {
                if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ) {
                    locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5000, 10, locationListener);
                } else {
                    MainActivity.toast(MainActivity.TOAST_NONE, "Can't start location. Please switch on location services");
                }
            } else {
                locationManager.removeUpdates (locationListener);
            }
        } catch (SecurityException e) {
            MainActivity.toast(MainActivity.TOAST_NONE, "Can't start location. Please give CanZE location permission");
        }
    }

    private void addVirtualFieldCommon(String virtualId, String unit, String dependantSids, VirtualFieldAction virtualFieldAction) {
        addVirtualFieldCommon(virtualId, 0, unit, dependantSids,virtualFieldAction);
    }

    private void addVirtualFieldCommon(String virtualId, int decimals, String unit, String dependantSids, VirtualFieldAction virtualFieldAction) {
        // create a list of field this new virtual field will depend on
        HashMap<String, Field> dependantFields = new HashMap<>();
        boolean allOk = true;
        for (String sid : dependantSids.split(";")) {
            Field field = getBySID(sid);
            if (field != null) {
                if (!field.getResponseId().equals("999999")) {
                    dependantFields.put(sid, field);
                } else { //else not ok, but no error toast display. This is a temporary hack to avoid toast overload while fixing _FieldsPh2
                    allOk = false;
                }
            } else {
                allOk = false;
                MainActivity.toast(MainActivity.TOAST_NONE, String.format(Locale.getDefault(), MainActivity.getStringSingle(R.string.format_NoSid), "Fields", sid));
            }
        }
        if (allOk) {
            Frame frame = Frames.getInstance().getById(0x800);
            if (frame == null) {
                MainActivity.toast(MainActivity.TOAST_NONE, "frame does not exist:0x800");
                MainActivity.debug("frame does not exist:0x800");
                return;
            }
            VirtualField virtualField = new VirtualField(virtualId, dependantFields, decimals, unit, virtualFieldAction);
            // a virtualfield is always ISO-TP, so we need to create a subframe for it
            Frame subFrame = Frames.getInstance().getById(0x800, virtualField.getResponseId());
            if (subFrame == null) {
                subFrame = new Frame(frame.getFromId(), frame.getInterval(), frame.getSendingEcu(), virtualField.getResponseId(), frame);
                Frames.getInstance().add(subFrame);
            }
            subFrame.addField(virtualField);
            virtualField.setFrame(subFrame);
            // add it to the list of fields
            add(virtualField);
        }
    }

    private void fillOneLine(String line) {
        if (line.contains("#")) line = line.substring(0, line.indexOf('#'));
        String[] tokens = line.split(",");
        if (tokens.length > FIELD_OPTIONS) {
            int frameId = Integer.parseInt(tokens[FIELD_ID].trim(), 16);
            Frame frame = Frames.getInstance().getById(frameId);
            if (frame == null) {
                MainActivity.debug("frame does not exist:" + tokens[FIELD_ID].trim());
            } else {
                if (frameId < 0x800 || frameId > 0x8ff) {
                    short options = Short.parseShort(tokens[FIELD_OPTIONS].trim(), 16);
                    // ensure this field matches the selected car
                    if ((options & MainActivity.car) != 0 && (!tokens[FIELD_RESPONSE_ID].trim().startsWith("7") || tokens[FIELD_RESPONSE_ID].trim().toLowerCase().startsWith("7e"))) {
                        //Create a new field object and fill his  data
                        //MainActivity.debug(tokens[FIELD_SID] + " " + tokens[FIELD_ID] + "." + tokens[FIELD_FROM] + "." + tokens[FIELD_RESPONSE_ID]);
                        try {
                            Field field = new Field(
                                    tokens[FIELD_SID].trim(),
                                    frame,
                                    Short.parseShort(tokens[FIELD_FROM].trim()),
                                    Short.parseShort(tokens[FIELD_TO].trim()),
                                    Double.parseDouble(tokens[FIELD_RESOLUTION].trim()),
                                    Integer.parseInt(tokens[FIELD_DECIMALS].trim()),
                                    Double.parseDouble(tokens[FIELD_OFFSET].trim()),
                                    tokens[FIELD_UNIT].trim(),
                                    tokens[FIELD_RESPONSE_ID].trim(),
                                    options,
                                    (tokens.length > FIELD_NAME) ? tokens[FIELD_NAME] : "",
                                    (tokens.length > FIELD_LIST) ? tokens[FIELD_LIST] : ""
                            );

                            // we are maintaining a list of all fields in a frame so we can very
                            // quickly update all fields when a message (=frame data) comes in
                            // note that for free frames a frame is identified by it's ID and itś definition
                            // is entirely given
                            // for an ISOTP frame (diagnostics) frame, the frame is just a skeleton and
                            // the definition is entirely dependant on the responseID. Therefor, when an
                            // ISOTP field is defined, new frames are created dynamically
                            if (field.isIsoTp()) {
                                Frame subFrame = Frames.getInstance().getById(frameId, field.getResponseId());
                                if (subFrame == null) {
                                    subFrame = new Frame(frame.getFromId(), frame.getInterval(), frame.getSendingEcu(), field.getResponseId(), frame);
                                    Frames.getInstance().add(subFrame);
                                }
                                subFrame.addField(field);
                                field.setFrame(subFrame);
                            } else {
                                frame.addField(field);
                            }

                            // add the field to the list of available fields
                            add(field);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                } else {
                    addVirtualField(tokens[FIELD_RESPONSE_ID].trim());
                }
            }
        }
    }

    private void fillFromInputStream(InputStream inputStream) {
        try (BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream))) {
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                fillOneLine(line);
            }
        } catch (IOException e) {
            FirebaseCrashlytics.getInstance().recordException(e);
            MainActivity.toast(MainActivity.TOAST_NONE, "Error reading from stream: " + e.getMessage());
        }
    }

    private void fillFromFile(String filename) {
        try {
            fillFromInputStream(new FileInputStream(filename));
        } catch (FileNotFoundException e) {
            MainActivity.toast(MainActivity.TOAST_NONE, "Can't access file " + filename);
        }
    }

    private void fillFromAsset(String assetName) {
        try {
            AssetManager assetManager = MainActivity.getInstance().getAssets();
            fillFromInputStream(assetManager.open(assetName));
        } catch (IOException e) {
            MainActivity.toast(MainActivity.TOAST_NONE, "Can't access asset " + assetName);
            FirebaseCrashlytics.getInstance().recordException(e);
        }
    }

    public void load() {
        load("");
    }

    /**
     * Loads fields from an asset.
     * @param assetName Name of the asset file. If empty, loads default fields.
     */

    public void load(String assetName) {
        fields.clear();
        fieldsBySid.clear();

        // if settings were not done, no fields would be loaded from file, and then the system will
        // complain because it can't get register the virtual fields because it cannot find the
        // required dependantfields.
        if (MainActivity.device == null) return;

        if (assetName.equals("")) {
            fillFromAsset(getDefaultAssetName());
            addVirtualFields();
        } else {
            fillFromAsset(assetName);
        }
        MainActivity.getInstance().registerApplicationFields(); // this registers i.e. speed for save driving mode
    }

    /**
     * Loads fields from a Uri, typically provided by the Storage Access Framework.
     * This is the new method for Android 10+ to load user-provided files.
     * @param context The application context to get the ContentResolver.
     * @param fileUri The Uri of the file to load.
     */

    public void load(Context context, Uri fileUri) {
        fields.clear();
        fieldsBySid.clear();

        if (MainActivity.device == null) return;

        try {
            InputStream inputStream = context.getContentResolver().openInputStream(fileUri);
            if (inputStream != null) {
                fillFromInputStream(inputStream);
            } else {
                MainActivity.toast(MainActivity.TOAST_NONE, "Failed to open file stream from Uri.");
            }
        } catch (FileNotFoundException e) {
            MainActivity.toast(MainActivity.TOAST_NONE, "File not found for Uri: " + fileUri.toString());
            FirebaseCrashlytics.getInstance().recordException(e);
        }

        // Virtual fields are not added when loading from a research file, as per original logic.
        MainActivity.getInstance().registerApplicationFields();
    }

     /**
     * Gestisce l'avvio e l'arresto dei campi "autopropulsi", come il GPS.
     * Questo metodo viene chiamato da CanzeActivity durante onResume e onPause.
     *
     * @param responseId L'ID di risposta del campo da gestire.
     * @param start      True per avviare l'aggiornamento, false per fermarlo.
     */
    public void selfPropel(String responseId, boolean start) {
        // Al momento, l'unico campo autopropulso noto è il GPS (ID virtuale 610e).
        // Il suo responseId è "aff", che corrisponde a 2815 in decimale.
        if ("aff".equalsIgnoreCase(responseId)) {
            virtualFieldPropelGps(start);
        }
        // In futuro, se ci saranno altri campi autopropulsi,
        // si potranno aggiungere qui altri controlli (es. con switch o if/else).
    }

    public Field getBySID(String sid) {
        if (sid == null) return null;
        if (MainActivity.isSpring24() && "654.42".equalsIgnoreCase(sid)) {
            Field f = fieldsBySid.get("800.610f.24");
            if (f !=null) return f;
        }
        return fieldsBySid.get(sid.toLowerCase());
    }

    public int size() {
        return fields.size();
    }

    public Field get(int index) {
        if (index < 0 || index >= fields.size()) return null;
        // avoid a rare outofbounds crash when MainActivity.onCreate is reloading values from the
        // SQL while another thread is loading the fields.
        try {
            return fields.get(index);
        } catch (IndexOutOfBoundsException e) {
            return null;
        }
    }

    public void add(Field field) {
        fields.add(field);
        fieldsBySid.put(field.getSID(), field);
        //fieldsBySid.put(field.getCar()+"."+field.getSID(),field);
    }

    public void clearAllFields() {
        for (int i = 0; i < fields.size(); i++) {
            Field f = fields.get(i);
            if(f!=null)
                fields.get(i).setValue(0);
        }
    }

    public ArrayList<Field> getAllFields() {
        return fields;
    }

    private String getDefaultAssetName() {
        // note - we might ditch non-alt mode. I doubt if it's worth the effort for CanSee dongle only
        if (MainActivity.isZOE()) {
            if (MainActivity.altFieldsMode) {
                return MainActivity.getAssetPrefix() + "_FieldsAlt.csv";
            }
        }
        return MainActivity.getAssetPrefix() + "_Fields.csv";
    }
}
