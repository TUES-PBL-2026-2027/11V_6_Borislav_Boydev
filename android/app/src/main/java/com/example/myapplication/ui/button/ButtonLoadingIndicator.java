package com.example.myapplication.ui.button;

import android.content.Context;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;

import com.example.myapplication.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicatorSpec;
import com.google.android.material.progressindicator.IndeterminateDrawable;

final class ButtonLoadingIndicator implements Loadable {
    private final MaterialButton button;
    private boolean loading;
    private CharSequence savedText;
    private CharSequence savedContentDescription;
    private Drawable savedIcon;
    private int savedIconGravity;
    private int savedIconPadding;
    private boolean savedClickable;
    ButtonLoadingIndicator(@NonNull MaterialButton button) {
        this.button = button;
    }
    @Override
    public void setLoading(boolean loading) {
        if (this.loading == loading) {
            return;
        }
        this.loading = loading;
        if (loading) {
            show();
        } else {
            hide();
        }
    }
    @Override
    public boolean isLoading() {
        return loading;
    }
    private void show() {
        savedText = button.getText();
        savedContentDescription = button.getContentDescription();
        savedIcon = button.getIcon();
        savedIconGravity = button.getIconGravity();
        savedIconPadding = button.getIconPadding();
        savedClickable = button.isClickable();
        button.setContentDescription(savedText);
        ViewCompat.setStateDescription(button, button.getContext().getString(R.string.button_loading));
        Drawable spinner = createSpinner(button.getContext(), button.getCurrentTextColor());
        button.setText(null);
        button.setIconPadding(0);
        button.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        button.setIcon(spinner);
        spinner.setVisible(true, true);
        button.setClickable(false);
    }
    private void hide() {
        Drawable spinner = button.getIcon();
        if (spinner != null) {
            spinner.setVisible(false, false);
        }
        button.setIcon(savedIcon);
        button.setIconGravity(savedIconGravity);
        button.setIconPadding(savedIconPadding);
        button.setText(savedText);
        button.setContentDescription(savedContentDescription);
        ViewCompat.setStateDescription(button, null);
        button.setClickable(savedClickable);
        savedText = null;
        savedIcon = null;
        savedContentDescription = null;
    }
    private static Drawable createSpinner(Context context, int color) {
        CircularProgressIndicatorSpec spec = new CircularProgressIndicatorSpec(context, null, 0, com.google.android.material.R.style.Widget_Material3_CircularProgressIndicator_ExtraSmall);
        spec.indicatorColors = new int[]{color};
        return IndeterminateDrawable.createCircularDrawable(context, spec);
    }
}
