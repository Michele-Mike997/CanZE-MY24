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
import java.util.HashSet;
import java.util.Set;

import mike.canze.activities.MainActivity;
import mike.canze.actors.Field;
import mike.canze.actors.Fields;
import mike.canze.adapters.LoggerField;
import mike.canze.interfaces.FieldListener;

public class LoggingLogger implements FieldListener {

    /* ****************************
     * Singleton stuff
     * ****************************/

    private static LoggingLogger loggingLogger = null;

    private LoggingLogger() {
        load();
    }

    public static LoggingLogger getInstance() {
        if(loggingLogger ==null) loggingLogger =new LoggingLogger();
        return loggingLogger;
    }

    /* ****************************
     * fields to register
     * ****************************/

    private final ArrayList<LoggerField> loggerFields = new ArrayList<>();

    public  ArrayList<LoggerField> getLoggingFields()
    {
        return loggerFields;
    }

    /**
     *
     * @param field     field to add to the logger
     * @param interval  in secondes!
     */
    public void add(Field field, int interval) {
        LoggerField loggerField = new LoggerField(field,interval);
        if(!loggerFields.contains(loggerField)) {
            MainActivity.device.addApplicationField(field, interval * 1000);
            loggerFields.add(loggerField);
            save();
        }
    }

    public Field getField(int index) {
        return loggerFields.get(index).field;
    }

    public Integer getIntnerval(int index) {
        return loggerFields.get(index).interval;
    }

    public int size() {
        return loggerFields.size();
    }

    public void remove(int index) {
        loggerFields.remove(index);
        save();
    }

    public void remove(Field field) {
        if (field == null) return;
        for (int i = loggerFields.size() - 1; i >= 0; i--) {
            if (loggerFields.get(i).field != null && loggerFields.get(i).field.getSID().equals(field.getSID())) {
                loggerFields.remove(i);
            }
        }
        save();
    }

    public void clear() {
        loggerFields.clear();
        save();
    }

    /* ****************************
     * save / load a set of SIDs
     * ****************************/

    public void save()
    {
        SharedPreferences settings = MainActivity.getInstance().getSharedPreferences(MainActivity.PREFERENCES_FILE, 0);
        SharedPreferences.Editor editor = settings.edit();
        editor.putStringSet("loggingFields",getFields());
        editor.putStringSet("loggingIntervals",getIntervals());
        editor.apply();
    }

    public void load()
    {
        SharedPreferences settings = MainActivity.getInstance().getSharedPreferences(MainActivity.PREFERENCES_FILE, 0);
        Set<String> loggingFields = settings.getStringSet("loggingFields",new HashSet<String>());
        Set<String> loggingIntervals = settings.getStringSet("loggingIntervals",new HashSet<String>());
        setFieldsIntervals(loggingFields,loggingIntervals);
    }

    public HashSet<String> getFields()
    {
        HashSet<String> result = new HashSet<>();
        for(int i=0; i<size(); i++)
        {
            result.add(loggerFields.get(i).field.getSID());
            MainActivity.debug("LoggerSize Save Field "+i+" = "+loggerFields.get(i).field.getSID());
        }
            return result;
    }

    public HashSet<String> getIntervals()
    {
        HashSet<String> result = new HashSet<>();
        for(int i=0; i<size(); i++)
        {
            result.add(loggerFields.get(i).interval+"");
            MainActivity.debug("LoggerSize Save Interval "+i+" = "+loggerFields.get(i).interval);
        }
        return result;
    }

    public void setFieldsIntervals(Set<String> fields, Set<String> intervalls)
    {
        clear();

        MainActivity.debug("LoggerSize Load = "+fields.size());

        String[] fieldArray = fields.toArray(new String[fields.size()]);
        String[] intervalArray = intervalls.toArray(new String[intervalls.size()]);

        if(fieldArray.length==intervalArray.length) {
            for (int i = 0; i < fieldArray.length; i++) {
                add(Fields.getInstance().getBySID(fieldArray[i]), Integer.valueOf(intervalArray[i]));
            }
        }
        else MainActivity.debug("LoggingLogger: list of SID's ("+fieldArray.length+") has different size than list of intervals ("+intervalArray.length+").");
    }

    /* ****************************
     * loggingLogger stuff
     * ****************************/
    public void onFieldUpdateEvent(final Field field) {

    }
}
