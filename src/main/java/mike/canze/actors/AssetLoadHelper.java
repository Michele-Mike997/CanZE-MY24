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


import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

import android.content.Context;
import android.content.res.AssetManager;

import mike.canze.activities.MainActivity;
import mike.canze.classes.Crashlytics;

public class AssetLoadHelper {

    public static BufferedReader getBufferedReaderFromAsset (String asset) {
        try {
            Context myContext = MainActivity.getInstance().getApplicationContext();
            // call getAssets() on the private Context myContext
            if (myContext == null) return null;
            AssetManager assetmanager = myContext.getAssets();
            if (assetmanager == null) return null;
            InputStream inputStream = assetmanager.open(asset);

            // BufferedReader handles encoding, default is UTF-8, which is what we use
            InputStreamReader inputStreamReader = new InputStreamReader (inputStream);
            return new BufferedReader (inputStreamReader);

        } catch (FileNotFoundException e) {
            // do nothing, so return null
        } catch (IOException | NullPointerException e) {
            Crashlytics.logString("loading asset:[" + asset + "]");
            Crashlytics.logException(e);
        } // Catching null is bad practice, but I have seen one thrown by myContext.getAssets();

        return null;
    }
}
