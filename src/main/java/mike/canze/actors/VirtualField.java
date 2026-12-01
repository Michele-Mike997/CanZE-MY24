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

import java.util.Collection;
import java.util.HashMap;

import mike.canze.interfaces.FieldListener;
import mike.canze.interfaces.VirtualFieldAction;

public class VirtualField extends Field implements FieldListener {

    // the list of fields this field depends on
    private final HashMap<String,Field> dependantFields;

    // the method to be executed for the calculation of this field
    private final VirtualFieldAction virtualFieldAction;


    public VirtualField(String responseId, HashMap<String,Field> dependantFields, int decimals, String unit, VirtualFieldAction virtualFieldAction)
    {
        // virtual frame added in the initialization block
        // super(Frames.getInstance().createVirtualIfNotExists(id), 0, 0, 1, 1, 0, unit, "", "", 0);
        // We're creating a new Field, frame 800, bit position 24-31, resolution 1, decimals 0, offset 0, given unit, empty requestId, given responseId, generic car
        super("", Frames.getInstance().getById(0x800), (short)24, (short)31, 1, 0, 0, unit, responseId, (short)0, null, null);

        // register dependant listeners
        for (Field field : dependantFields.values()) {
            if(field!=null)
                field.addListener(this);
        }

        this.dependantFields    = dependantFields;
        this.virtualFieldAction = virtualFieldAction;
        this.virtual            = true;
        this.setUnit(unit);
        this.setDecimals(decimals);
    }

    @Override
    public void onFieldUpdateEvent(Field field) {
        if(virtualFieldAction!=null) {
            setValue(virtualFieldAction.updateValue(dependantFields));
        }
    }

    @Override
    public void removeListener(FieldListener fieldListener)
    {
        // remove our listener
        super.removeListener(fieldListener);

        // remove listeners to dependant listeners
        for (Field field : dependantFields.values()) {
            fieldListeners.remove(this);
        }
    }

    public Collection<Field> getFields()
    {
        return dependantFields.values();
    }
}
