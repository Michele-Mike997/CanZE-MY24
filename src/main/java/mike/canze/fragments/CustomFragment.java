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
import android.graphics.drawable.Drawable;
import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import mike.canze.R;
import mike.canze.activities.MainActivity;
import mike.canze.classes.Activity;
import mike.canze.classes.ActivityRegistry;


public class CustomFragment extends Fragment {

    public CustomFragment() {
        // Required empty public constructor
    }

    public static final int BUTTONCOUNT = 14;

    private View view;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_custom, container, false);
        this.view=view;
        loadButtons();
        return view;
    }

    @Override
    public void onResume()
    {
        super.onResume();
        loadButtons();
    }

    public void loadButtons()
    {
        ActivityRegistry registry = ActivityRegistry.getInstance();

        for(int i=0; i<BUTTONCOUNT; i++)
        {
            int buttonId = getResources().getIdentifier("buttonC" + i, "id",MainActivity.getInstance().getApplicationContext().getPackageName());
            Button button = view.findViewById(buttonId);
            if(i<registry.selectedSize())
            {
                Activity a = registry.selectedGet(i);
                button.setText(a.getTitle());

                //int drawableId = getResources().getIdentifier(a.getDrawable(), "id",MainActivity.getInstance().getApplicationContext().getPackageName());
                Drawable icon=this.getResources().getDrawable(a.getDrawable()); //drawableId);
                button.setCompoundDrawablesWithIntrinsicBounds(icon,null,null,null);
                activateButton(view,buttonId,a.getClassOf());
                button.setVisibility(View.VISIBLE);
            }
            // hide button
            else button.setVisibility(View.INVISIBLE);
        }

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
                CustomFragment.this.startActivityForResult(intent, MainActivity.LEAVE_BLUETOOTH_ON);
            }
        });
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        MainActivity.getInstance().onActivityResult(requestCode, resultCode, data);
    }
}
