package com.example.myapplication.ui.main;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.example.myapplication.R;

/** Stands in for a tab whose screen is not built yet. */
public final class PlaceholderFragment extends Fragment {

    private static final String ARG_TITLE = "title";

    @NonNull
    public static PlaceholderFragment newInstance(@StringRes int title) {
        Bundle args = new Bundle();
        args.putInt(ARG_TITLE, title);
        PlaceholderFragment fragment = new PlaceholderFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_placeholder, container, false);
        TextView title = view.findViewById(R.id.placeholder_title);
        title.setText(requireArguments().getInt(ARG_TITLE));
        return view;
    }
}
