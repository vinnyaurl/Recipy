package com.example.recipy;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.example.recipy.adapter.RecipeAdapter;
import com.example.recipy.database.DatabaseHelper;
import com.example.recipy.database.SessionManager;
import com.example.recipy.model.Recipe;
import com.google.android.material.button.MaterialButton;

public class FavoritesFragment extends Fragment {

    private DatabaseHelper db;
    private SessionManager session;
    private RecipeAdapter adapter;

    private RecyclerView rvFavorites;
    private View layoutEmpty;

    public FavoritesFragment() {
        super(R.layout.fragment_favorites);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db = DatabaseHelper.getInstance(requireContext());
        session = new SessionManager(requireContext());

        rvFavorites = view.findViewById(R.id.rvFavorites);
        layoutEmpty = view.findViewById(R.id.layoutFavoritesEmpty);
        MaterialButton btnExplore = view.findViewById(R.id.btnExploreRecipes);

        adapter = new RecipeAdapter(RecipeAdapter.Layout.GRID, new RecipeAdapter.Listener() {
            @Override
            public void onRecipeClick(Recipe recipe) {
                RecipeDetailActivity.start(requireContext(), recipe.getId());
            }

            @Override
            public void onFavoriteClick(Recipe recipe, int position) {
                db.removeFavorite(session.getEmail(), recipe.getId());
                adapter.removeAt(position);
                updateEmptyState();
                notifyFavoritesChanged();
            }
        });
        rvFavorites.setAdapter(adapter);

        btnExplore.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateTo(R.id.nav_home);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadFavorites();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) {
            loadFavorites();
        }
    }

    private boolean isUiAlive() {
        return isAdded() && getView() != null;
    }

    private void loadFavorites() {
        if (!isUiAlive()) return;
        adapter.setRecipes(db.getFavorites(session.getEmail()));
        updateEmptyState();
    }

    private void updateEmptyState() {
        boolean empty = adapter.getItemCount() == 0;
        layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvFavorites.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void notifyFavoritesChanged() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).refreshFavoritesBadge();
        }
    }
}