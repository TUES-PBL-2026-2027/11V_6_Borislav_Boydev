package tues.sipy.app.data.remote;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONException;
import org.json.JSONObject;

public interface ResponseParser<T> {

    @Nullable
    T parse(@NonNull JSONObject json) throws JSONException;
}
