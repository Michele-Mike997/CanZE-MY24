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

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import java.io.BufferedWriter;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import mike.canze.R;
import mike.canze.activities.MainActivity;
import mike.canze.actors.UriHelper;

import static mike.canze.activities.MainActivity.TAG;
import static mike.canze.activities.MainActivity.debug;

public class DebugLogger {

    /* ****************************
     * Singleton stuff
     * ****************************/

    private final static DebugLogger instance = new DebugLogger();

    private DebugLogger() {
    }

    public static DebugLogger getInstance() {
        return instance;
    }

    /* ****************************
     * Datalogger stuff
     * ****************************/

    private SimpleDateFormat sdf = new SimpleDateFormat(MainActivity.getStringSingle(R.string.format_YMDHMS), Locale.US);
    private boolean firstLog = true;
    private Uri logUri = null;

    private boolean isCreated() {
        return (logUri != null);
    }

    private boolean createNewLog() {
        Context context = MainActivity.getInstance().getApplicationContext();
        if (context == null) {
            Log.d(TAG, "DebugLogger.createNewLog: Application context is null");
            return false;
        }

        String fileName = "debug-" + sdf.format(Calendar.getInstance().getTime()) + ".log";
        logUri = UriHelper.createPublicDownloadUri(context, fileName, "text/plain");

        if (logUri == null) {
            Log.d(TAG, "DebugLogger.createNewLog: can't create log Uri for file:" + fileName);
            return false;
        }

        try {
            OutputStream os = context.getContentResolver().openOutputStream(logUri, "w");
            if (os != null) {
                BufferedWriter bufferedWriter = new BufferedWriter(new OutputStreamWriter(os, StandardCharsets.UTF_8));
                bufferedWriter.append("Datetime,Message\n");
                bufferedWriter.close();

                sdf = new SimpleDateFormat(MainActivity.getStringSingle(R.string.format_YMDHMSs), Locale.US);
                return true;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        logUri = null;
        return false;
    }

    /**
     * Appends a line of text to the log file
     *
     * @param text the text line. A CR will be added automatically
     */
    public void log(String text) {
        if (logUri == null && firstLog) createNewLog();
        firstLog = false;

        if (logUri != null) {
            Context context = MainActivity.getInstance().getApplicationContext();
            if (context != null) {
                try {
                    OutputStream os = context.getContentResolver().openOutputStream(logUri, "wa");
                    if (os != null) {
                        BufferedWriter bufferedWriter = new BufferedWriter(new OutputStreamWriter(os, StandardCharsets.UTF_8));
                        bufferedWriter.append(sdf.format(Calendar.getInstance().getTime())).append(",").append(text).append("\n");
                        bufferedWriter.close();
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                    logUri = null;
                }
            }
        }
    }

    public void finalizeLog() {
        if (logUri != null) {
            Context context = MainActivity.getInstance().getApplicationContext();
            if (context != null) {
                UriHelper.finalizePendingUri(context, logUri);
            }
        }
    }

}
