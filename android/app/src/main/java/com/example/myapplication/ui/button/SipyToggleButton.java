package com.example.myapplication.ui.button;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.R;
import com.google.android.material.button.MaterialButton;

public class SipyToggleButton extends MaterialButton {
    @Nullable private CharSequence labelOff;
    @Nullable private CharSequence labelOn;
    public SipyToggleButton(@NonNull Context context) {
        this(context, null);
    }
    public SipyToggleButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.sipyToggleButtonStyle);
    }
    public SipyToggleButton(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setCheckable(true);
        TypedArray a = getContext().obtainStyledAttributes(attrs, R.styleable.SipyToggleButton, defStyleAttr, 0);
        try {
            labelOff = a.getText(R.styleable.SipyToggleButton_sipyLabelOff);
            labelOn = a.getText(R.styleable.SipyToggleButton_sipyLabelOn);
        } finally {
            a.recycle();
        }
        if (labelOff == null) {
            labelOff = getText();
        }
        addOnCheckedChangeListener((button, isChecked) -> syncLabel());
        syncLabel();
    }
    public void setLabels(@Nullable CharSequence off, @Nullable CharSequence on) {
        labelOff = off;
        labelOn = on;
        syncLabel();
    }
    private void syncLabel() {
        CharSequence label = isChecked() ? labelOn : labelOff;
        if (label != null) {
            setText(label);
        }
    }
}
