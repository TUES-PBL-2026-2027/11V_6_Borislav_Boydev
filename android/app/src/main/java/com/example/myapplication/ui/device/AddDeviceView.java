package tues.sipy.app.ui.device;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.data.DataError;
import tues.sipy.app.domain.validation.InputError;

public interface AddDeviceView {

    void showCodeError(@Nullable InputError error);

    void showClaimError(@NonNull DataError error);

    void setLoading(boolean loading);

    void finishAdded();
}
