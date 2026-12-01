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

package mike.canze.adapters;

import android.app.Activity;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.TextView;

import java.util.ArrayList;

import mike.canze.R;
import mike.canze.classes.LoggingLogger;
import mike.canze.adapters.LoggerField;

public class FieldAdapter extends ArrayAdapter<LoggerField> {
    private final Context context;
    private final int layoutResourceId;
    // the list will hold a reference to the entire data structure
    private final ArrayList<LoggerField> data;

    public FieldAdapter(Context context, int layoutResourceId, ArrayList<LoggerField> data)
    {
        super(context, layoutResourceId, data);
        this.layoutResourceId = layoutResourceId;
        this.context = context;
        this.data = data;
    }

    @Override
    public View getView(final int position, View convertView, ViewGroup parent)
    {
        View row = convertView;
        FieldHolder holder;

        if(row == null)
        {
            // this will inflate the XML layout to the row
            LayoutInflater inflater = ((Activity) context).getLayoutInflater();
            row = inflater.inflate(layoutResourceId, parent, false);

            holder = new FieldHolder();
            // get the references to the persons list information
            holder.field = row.findViewById(R.id.sid);
            holder.interval  = row.findViewById(R.id.interval);
            holder.deleteButton = row.findViewById(R.id.deleteButton);

            row.setTag(holder);
        }
        else
        {
            holder = (FieldHolder)row.getTag();
        }

        // get the person
        final LoggerField loggerField = data.get(position);
        // fill the list items
        holder.field.setText(loggerField.field.toString());
        holder.interval.setText(loggerField.interval+" s");
        holder.deleteButton.setOnClickListener(v -> {
            LoggingLogger.getInstance().remove(loggerField.field);
            notifyDataSetChanged();
        });

        return row;
    }

    /**
     * a static data class to hold a persons information as show in the list
     */
    static class FieldHolder
    {
        TextView field;
        TextView interval;
        Button deleteButton;
    }
}
