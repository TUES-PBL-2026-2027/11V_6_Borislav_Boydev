package com.example.myapplication.ui.button;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.R;
import com.google.android.material.button.MaterialButton;

public class SipyPrimaryButton extends MaterialButton implements Loadable {
    private final Loadable loadingIndicator;
    public SipyPrimaryButton(@NonNull Context context) {
        this(context, null);
    }
    public SipyPrimaryButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.sipyPrimaryButtonStyle);
    }
    public SipyPrimaryButton(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        loadingIndicator = new ButtonLoadingIndicator(this);
    }
    @Override
    public void setLoading(boolean loading) {
        loadingIndicator.setLoading(loading);
    }
    @Override
    public boolean isLoading() {
        return loadingIndicator.isLoading();
    }
}
