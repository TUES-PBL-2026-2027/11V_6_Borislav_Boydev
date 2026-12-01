package com.example.myapplication.ui.button;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.R;
import com.google.android.material.button.MaterialButton;

public class SipyTextButton extends MaterialButton {
    public SipyTextButton(@NonNull Context context) {
        this(context, null);
    }
    public SipyTextButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.sipyTextButtonStyle);
    }
    public SipyTextButton(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }
}
