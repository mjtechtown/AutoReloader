package com.mjtechtown.autoreloader;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

/** Dropdown rows in the current theme's text color. */
public class ThemedAdapter extends ArrayAdapter<String> {
    public ThemedAdapter(Context c, String[] items) {
        super(c, R.layout.spinner_item, items);
        setDropDownViewResource(R.layout.spinner_item);
    }

    @Override
    public View getView(int pos, View cv, ViewGroup parent) {
        TextView tv = (TextView) super.getView(pos, cv, parent);
        tv.setTextColor(Themes.textColor(getContext()));
        return tv;
    }

    @Override
    public View getDropDownView(int pos, View cv, ViewGroup parent) {
        TextView tv = (TextView) super.getDropDownView(pos, cv, parent);
        tv.setTextColor(Themes.textColor(getContext()));
        return tv;
    }
}
