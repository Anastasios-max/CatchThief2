package com.wezdragon.catchthief;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class MainPagerAdapter extends FragmentStateAdapter {

    public MainPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0:
                return new StatusFragment();     // Αρχική
            case 1:
                return new SettingsFragment();   // Ρυθμίσεις
            case 2:
                return new LogsFragment();       // Καταγραφικό / Αρχείο
            default:
                return new StatusFragment();
        }
    }

    @Override
    public int getItemCount() {
        return 3;
    }
}
