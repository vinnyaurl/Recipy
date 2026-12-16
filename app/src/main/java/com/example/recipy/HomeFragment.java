package com.example.recipy;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.recipy.adapter.CategoryAdapter;
import com.example.recipy.adapter.RecipeAdapter;
import com.example.recipy.database.DatabaseHelper;
import com.example.recipy.database.SessionManager;
import com.example.recipy.model.Category;
import com.example.recipy.model.Recipe;
import com.example.recipy.network.ApiService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public class HomeFragment extends Fragment {

    private ApiService api;
    private DatabaseHelper db;
    private SessionManager session;

    private RecipeAdapter recipeAdapter;
    private CategoryAdapter categoryAdapter;

    private TextView tvDiscoverTitle;
    private TextView tvFeaturedName;
    private TextView tvFeaturedMeta;
    private TextView tvHomeMessage;
    private ImageView imgFeatured;
    private ImageButton btnFeaturedFavorite;
    private MaterialButton btnRandom;
    private MaterialButton btnShowAll;
    private View layoutRecipeOfTheDay;
    private CircularProgressIndicator progressHome;

    private Recipe featuredRecipe;
    private boolean featuredAvailable = true;
    private boolean featuredLoading = false;
    private int recipesRequestId = 0;

    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        api = ApiService.getInstance(requireContext());
        db = DatabaseHelper.getInstance(requireContext());
        session = new SessionManager(requireContext());

        TextView tvGreeting = view.findViewById(R.id.tvGreeting);
        ImageButton btnProfileShortcut = view.findViewById(R.id.btnProfileShortcut);
        View layoutSearchBar = view.findViewById(R.id.layoutSearchBar);
        View cardFeaturedRecipe = view.findViewById(R.id.cardFeaturedRecipe);
        RecyclerView rvCategories = view.findViewById(R.id.rvCategories);
        RecyclerView rvRecipes = view.findViewById(R.id.rvRecipes);

        tvDiscoverTitle = view.findViewById(R.id.tvDiscoverTitle);
        tvFeaturedName = view.findViewById(R.id.tvFeaturedName);
        tvFeaturedMeta = view.findViewById(R.id.tvFeaturedMeta);
        tvHomeMessage = view.findViewById(R.id.tvHomeMessage);
        imgFeatured = view.findViewById(R.id.imgFeaturedRecipe);
        btnFeaturedFavorite = view.findViewById(R.id.btnFeaturedFavorite);
        btnRandom = view.findViewById(R.id.btnRandom);
        btnShowAll = view.findViewById(R.id.btnShowAll);
        layoutRecipeOfTheDay = view.findViewById(R.id.layoutRecipeOfTheDay);
        progressHome = view.findViewById(R.id.progressHome);

        String name = session.getName();
        if (name.isEmpty()) {
            tvGreeting.setText(R.string.home_greeting_default);
        } else {
            tvGreeting.setText(getString(R.string.home_greeting, name));
        }

        recipeAdapter = new RecipeAdapter(RecipeAdapter.Layout.GRID, new RecipeAdapter.Listener() {
            @Override
            public void onRecipeClick(Recipe recipe) {
                RecipeDetailActivity.start(requireContext(), recipe.getId());
            }

            @Override
            public void onFavoriteClick(Recipe recipe, int position) {
                boolean nowFavorite = db.toggleFavorite(session.getEmail(), recipe);
                recipe.setFavorite(nowFavorite);
                recipeAdapter.refreshItem(position);
                syncFeaturedFavorite();
                notifyFavoritesChanged();
            }
        });
        rvRecipes.setAdapter(recipeAdapter);

        categoryAdapter = new CategoryAdapter(this::onCategorySelected);
        rvCategories.setAdapter(categoryAdapter);

        btnProfileShortcut.setOnClickListener(v -> navigateTo(R.id.nav_profile));
        layoutSearchBar.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openSearchWithKeyboard();
            }
        });
        btnRandom.setOnClickListener(v -> loadFeatured());
        btnShowAll.setOnClickListener(v -> {
            categoryAdapter.selectAll();
            onCategorySelected(Category.all());
        });
        cardFeaturedRecipe.setOnClickListener(v -> {
            if (featuredRecipe != null) {
                RecipeDetailActivity.start(requireContext(), featuredRecipe.getId());
            }
        });
        btnFeaturedFavorite.setOnClickListener(v -> toggleFeaturedFavorite());

        loadCategories();
        loadFeatured();
        loadRecipes();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (isUiAlive()) {
            refreshFavoriteState();
            if (featuredRecipe == null && !featuredLoading) {
                loadFeatured();
            }
        }
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden && isUiAlive()) {
            refreshFavoriteState();
        }
    }

    private boolean isUiAlive() {
        return isAdded() && getView() != null;
    }

    private void navigateTo(int menuItemId) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).navigateTo(menuItemId);
        }
    }

    private void notifyFavoritesChanged() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).refreshFavoritesBadge();
        }
    }

    private void loadCategories() {
        api.getCategories(new ApiService.Callback<List<Category>>() {
            @Override
            public void onSuccess(List<Category> result) {
                if (!isUiAlive()) return;
                categoryAdapter.setCategories(result);
            }

            @Override
            public void onError(String message) {
                if (!isUiAlive()) return;
                categoryAdapter.setCategories(Collections.singletonList(Category.all()));
            }
        });
    }

    private void loadFeatured() {
        featuredLoading = true;
        btnRandom.setEnabled(false);

        api.getRandomRecipe(new ApiService.Callback<Recipe>() {
            @Override
            public void onSuccess(Recipe result) {
                if (!isUiAlive()) return;
                featuredLoading = false;
                btnRandom.setEnabled(true);

                result.setFavorite(db.isFavorite(session.getEmail(), result.getId()));
                featuredRecipe = result;
                featuredAvailable = true;
                bindFeatured(result);
                updateFeaturedVisibility();
            }

            @Override
            public void onError(String message) {
                if (!isUiAlive()) return;
                featuredLoading = false;
                btnRandom.setEnabled(true);

                if (featuredRecipe == null) {
                    featuredAvailable = false;
                    updateFeaturedVisibility();
                } else {
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void loadRecipes() {
        final int requestId = ++recipesRequestId;
        Category category = categoryAdapter.getSelectedCategory();

        recipeAdapter.setRecipes(null);
        hideMessage();
        progressHome.setVisibility(View.VISIBLE);

        ApiService.Callback<List<Recipe>> callback = new ApiService.Callback<List<Recipe>>() {
            @Override
            public void onSuccess(List<Recipe> result) {
                if (!isUiAlive() || requestId != recipesRequestId) return;
                progressHome.setVisibility(View.GONE);

                applyFavorites(result);
                recipeAdapter.setRecipes(result);

                if (result.isEmpty()) {
                    showMessage(getString(R.string.home_empty), false);
                }
            }

            @Override
            public void onError(String message) {
                if (!isUiAlive() || requestId != recipesRequestId) return;
                progressHome.setVisibility(View.GONE);
                showMessage(message + "\n" + getString(R.string.message_tap_retry), true);
            }
        };

        if (category.isAll()) {
            api.getDiscoverRecipes(callback);
        } else {
            api.getRecipesByCategory(category.getName(), callback);
        }
    }

    private void onCategorySelected(Category category) {
        if (category.isAll()) {
            tvDiscoverTitle.setText(R.string.home_discover);
            btnShowAll.setVisibility(View.GONE);
        } else {
            tvDiscoverTitle.setText(getString(R.string.home_category_title, category.getName()));
            btnShowAll.setVisibility(View.VISIBLE);
        }
        updateFeaturedVisibility();
        loadRecipes();
    }

    private void retryAll() {
        if (categoryAdapter.getItemCount() <= 1) {
            loadCategories();
        }
        if (featuredRecipe == null && !featuredLoading) {
            loadFeatured();
        }
        loadRecipes();
    }

    private void bindFeatured(Recipe recipe) {
        tvFeaturedName.setText(recipe.getName());
        tvFeaturedMeta.setText(recipe.getMeta());
        btnFeaturedFavorite.setSelected(recipe.isFavorite());

        if (recipe.getThumb().isEmpty()) {
            Glide.with(imgFeatured).clear(imgFeatured);
            imgFeatured.setImageDrawable(null);
        } else {
            Glide.with(imgFeatured)
                    .load(recipe.getThumb())
                    .centerCrop()
                    .into(imgFeatured);
        }
    }

    private void updateFeaturedVisibility() {
        boolean show = featuredAvailable && categoryAdapter.getSelectedCategory().isAll();
        layoutRecipeOfTheDay.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void toggleFeaturedFavorite() {
        if (featuredRecipe == null) return;
        boolean nowFavorite = db.toggleFavorite(session.getEmail(), featuredRecipe);
        featuredRecipe.setFavorite(nowFavorite);
        btnFeaturedFavorite.setSelected(nowFavorite);
        refreshFavoriteState();
        notifyFavoritesChanged();
    }

    private void syncFeaturedFavorite() {
        if (featuredRecipe == null) return;
        boolean favorite = db.isFavorite(session.getEmail(), featuredRecipe.getId());
        featuredRecipe.setFavorite(favorite);
        btnFeaturedFavorite.setSelected(favorite);
    }

    private void applyFavorites(List<Recipe> recipes) {
        Set<String> ids = db.getFavoriteIds(session.getEmail());
        for (Recipe recipe : recipes) {
            recipe.setFavorite(ids.contains(recipe.getId()));
        }
    }

    private void refreshFavoriteState() {
        applyFavorites(recipeAdapter.getItems());
        recipeAdapter.notifyDataSetChanged();
        syncFeaturedFavorite();
    }

    private void showMessage(String text, boolean retry) {
        tvHomeMessage.setText(text);
        tvHomeMessage.setVisibility(View.VISIBLE);
        tvHomeMessage.setClickable(retry);
        tvHomeMessage.setOnClickListener(retry ? v -> retryAll() : null);
    }

    private void hideMessage() {
        tvHomeMessage.setVisibility(View.GONE);
    }
}