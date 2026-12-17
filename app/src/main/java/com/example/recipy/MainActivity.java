package com.example.recipy;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.recipy.database.DatabaseHelper;
import com.example.recipy.database.SessionManager;
import com.example.recipy.util.InsetsHelper;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private static final String TAG_HOME = "tab_home";
    private static final String TAG_SEARCH = "tab_search";
    private static final String TAG_FAVORITES = "tab_favorites";
    private static final String TAG_PROFILE = "tab_profile";
    private static final String[] ALL_TAGS = {TAG_HOME, TAG_SEARCH, TAG_FAVORITES, TAG_PROFILE};

    private BottomNavigationView bottomNavigation;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        InsetsHelper.enableEdgeToEdge(this);

        session = new SessionManager(this);
        if (!session.isLoggedIn()) {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        setContentView(R.layout.activity_main);
        bottomNavigation = findViewById(R.id.bottomNavigation);
        applyWindowInsets();

        if (savedInstanceState == null) {
            Fragment home = new HomeFragment();
            Fragment search = new SearchFragment();
            Fragment favorites = new FavoritesFragment();
            Fragment profile = new ProfileFragment();

            getSupportFragmentManager().beginTransaction()
                    .setReorderingAllowed(true)
                    .add(R.id.fragmentContainer, home, TAG_HOME)
                    .add(R.id.fragmentContainer, search, TAG_SEARCH)
                    .add(R.id.fragmentContainer, favorites, TAG_FAVORITES)
                    .add(R.id.fragmentContainer, profile, TAG_PROFILE)
                    .hide(search)
                    .hide(favorites)
                    .hide(profile)
                    .commit();
        }

        bottomNavigation.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (bottomNavigation.getSelectedItemId() != R.id.nav_home) {
                    bottomNavigation.setSelectedItemId(R.id.nav_home);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bottomNavigation != null) {
            refreshFavoritesBadge();
        }
    }

    private void applyWindowInsets() {
        View root = findViewById(R.id.rootMain);
        View container = findViewById(R.id.fragmentContainer);
        View divider = findViewById(R.id.viewNavDivider);

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            boolean keyboardVisible = windowInsets.isVisible(WindowInsetsCompat.Type.ime());

            view.setPadding(bars.left, 0, bars.right, 0);
            container.setPadding(0, bars.top, 0, keyboardVisible ? ime.bottom : 0);
            bottomNavigation.setPadding(0, 0, 0, bars.bottom);

            int navVisibility = keyboardVisible ? View.GONE : View.VISIBLE;
            bottomNavigation.setVisibility(navVisibility);
            divider.setVisibility(navVisibility);

            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(root);
    }

    public void navigateTo(int menuItemId) {
        bottomNavigation.setSelectedItemId(menuItemId);
    }

    public void refreshFavoritesBadge() {
        int count = DatabaseHelper.getInstance(this).getFavoriteCount(session.getEmail());
        if (count <= 0) {
            bottomNavigation.removeBadge(R.id.nav_favorites);
            return;
        }
        BadgeDrawable badge = bottomNavigation.getOrCreateBadge(R.id.nav_favorites);
        badge.setBackgroundColor(ContextCompat.getColor(this, R.color.rf_primary_deep));
        badge.setBadgeTextColor(ContextCompat.getColor(this, R.color.rf_surface));
        badge.setNumber(count);
    }

    private void showTab(int menuItemId) {
        String targetTag = tagFor(menuItemId);
        FragmentManager manager = getSupportFragmentManager();
        FragmentTransaction transaction = manager.beginTransaction().setReorderingAllowed(true);

        for (String tag : ALL_TAGS) {
            Fragment fragment = manager.findFragmentByTag(tag);
            if (fragment == null) {
                continue;
            }
            if (tag.equals(targetTag)) {
                transaction.show(fragment);
            } else {
                transaction.hide(fragment);
            }
        }
        transaction.commit();
    }

    private String tagFor(int menuItemId) {
        if (menuItemId == R.id.nav_search) return TAG_SEARCH;
        if (menuItemId == R.id.nav_favorites) return TAG_FAVORITES;
        if (menuItemId == R.id.nav_profile) return TAG_PROFILE;
        return TAG_HOME;
    }
}