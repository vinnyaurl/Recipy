package com.example.recipy;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.recipy.database.DatabaseHelper;
import com.example.recipy.database.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class ProfileFragment extends Fragment {

    private DatabaseHelper db;
    private SessionManager session;

    private TextView tvInitials;
    private TextView tvName;
    private TextView tvEmail;
    private TextView tvFavoriteCount;

    public ProfileFragment() {
        super(R.layout.fragment_profile);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db = DatabaseHelper.getInstance(requireContext());
        session = new SessionManager(requireContext());

        tvInitials = view.findViewById(R.id.tvProfileInitials);
        tvName = view.findViewById(R.id.tvProfileName);
        tvEmail = view.findViewById(R.id.tvProfileEmail);
        tvFavoriteCount = view.findViewById(R.id.tvFavoriteCount);
        View cardSavedFavorites = view.findViewById(R.id.cardSavedFavorites);
        MaterialButton btnLogout = view.findViewById(R.id.btnLogout);

        cardSavedFavorites.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateTo(R.id.nav_favorites);
            }
        });

        btnLogout.setOnClickListener(v -> showLogoutDialog());

        bindProfile();
    }

    @Override
    public void onResume() {
        super.onResume();
        bindProfile();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) {
            bindProfile();
        }
    }

    private boolean isUiAlive() {
        return isAdded() && getView() != null;
    }

    private void bindProfile() {
        if (!isUiAlive()) return;

        String email = session.getEmail();
        String name = session.getName();
        if (name.isEmpty() && email.contains("@")) {
            name = email.substring(0, email.indexOf('@'));
        }

        tvName.setText(name);
        tvEmail.setText(email);
        tvInitials.setText(session.getInitials());
        tvFavoriteCount.setText(String.valueOf(db.getFavoriteCount(email)));
    }

    private void showLogoutDialog() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.logout_confirm_title)
                .setMessage(R.string.logout_confirm_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_logout, (dialog, which) -> logout())
                .show();
    }

    private void logout() {
        session.logout();

        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}