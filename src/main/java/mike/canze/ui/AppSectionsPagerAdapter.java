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

package mike.canze.ui;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;
import java.util.ArrayList;

import mike.canze.fragments.CustomFragment;
import mike.canze.fragments.ExperimentalFragment;
import mike.canze.fragments.MainFragment;
import mike.canze.fragments.TechnicalFragment;

public class AppSectionsPagerAdapter extends FragmentPagerAdapter {

    private final ArrayList<Fragment> fragments = new ArrayList<>();

    public AppSectionsPagerAdapter(FragmentManager fm) {
        super(fm, FragmentPagerAdapter.BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT);

        fragments.add(new MainFragment());          // 0     
        fragments.add(new TechnicalFragment());     // 1     
        fragments.add(new ExperimentalFragment());  // 2
        fragments.add(new CustomFragment());        // 3
    }

    @NonNull
    @Override
    public Fragment getItem(int i) {
        return fragments.get(i);
    }

    @Override
    public int getCount() {
        return fragments.size();
    }
}