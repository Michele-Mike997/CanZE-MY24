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
import android.view.Menu;

import mike.canze.R;
import mike.canze.widgets.WidgetView;

public class WidgetActivity extends CanzeActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        widgetView=true;
        widgetClicked=true;

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_widget);

        WidgetView wv = findViewById(R.id.selectedWidget);
        wv.setClickable(false);
        if(WidgetView.selectedDrawable!=null) {
            wv.setDrawable(WidgetView.selectedDrawable);
            if(WidgetView.selectedDrawable.getField()!=null)
                wv.setFieldSID(WidgetView.selectedDrawable.getField().getSID());
            setTitle(WidgetView.selectedDrawable.getTitle());
        }

    }

    protected void initListeners () {}

    @Override
    protected void onDestroy() {
        WidgetView wv = findViewById(R.id.selectedWidget);
        wv.reset();

        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        widgetClicked=true;
    }

}
