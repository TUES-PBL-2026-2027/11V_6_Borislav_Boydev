package tues.sipy.app.data.remote.dto;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public final class Json {

    public interface ItemParser<T> {
        @NonNull
        T parse(@NonNull JSONObject item) throws JSONException;
    }

    private Json() {
    }

    @Nullable
    public static String optText(@NonNull JSONObject json, @NonNull String key) {
        return json.isNull(key) ? null : json.optString(key, null);
    }

    @NonNull
    public static <T> List<T> list(@NonNull JSONObject json, @NonNull String key, @NonNull ItemParser<T> parser)
            throws JSONException {
        JSONArray array = json.optJSONArray(key);
        List<T> items = new ArrayList<>();
        for (int i = 0; array != null && i < array.length(); i++) {
            items.add(parser.parse(array.getJSONObject(i)));
        }
        return items;
    }
}
