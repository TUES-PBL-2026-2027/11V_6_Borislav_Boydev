package com.example.myapplication.ui.button;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.R;
import com.google.android.material.button.MaterialButton;

public class SipyOutlinedButton extends MaterialButton {
    public SipyOutlinedButton(@NonNull Context context) {
        this(context, null);
    }
    public SipyOutlinedButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.sipyOutlinedButtonStyle);
    }
    public SipyOutlinedButton(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }
}
