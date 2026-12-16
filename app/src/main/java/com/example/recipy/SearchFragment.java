package com.example.recipy;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.example.recipy.adapter.CategoryAdapter;
import com.example.recipy.adapter.RecipeAdapter;
import com.example.recipy.database.DatabaseHelper;
import com.example.recipy.database.SessionManager;
import com.example.recipy.model.Category;
import com.example.recipy.model.Recipe;
import com.example.recipy.network.ApiService;
import com.example.recipy.util.SimpleTextWatcher;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class SearchFragment extends Fragment {

    private static final long SEARCH_DELAY_MS = 500;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable searchRunnable = this::loadResults;

    private ApiService api;
    private DatabaseHelper db;
    private SessionManager session;

    private RecipeAdapter resultsAdapter;
    private CategoryAdapter categoryAdapter;

    private TextInputEditText etSearch;
    private TextView tvResultsTitle;
    private TextView tvResultCount;
    private TextView tvEmptyTitle;
    private TextView tvEmptyMessage;
    private RecyclerView rvResults;
    private View layoutEmpty;
    private MaterialButton btnReset;
    private CircularProgressIndicator progress;

    private int requestId = 0;
    private boolean errorState = false;

    public SearchFragment() {
        super(R.layout.fragment_search);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        api = ApiService.getInstance(requireContext());
        db = DatabaseHelper.getInstance(requireContext());
        session = new SessionManager(requireContext());

        etSearch = view.findViewById(R.id.etSearch);
        tvResultsTitle = view.findViewById(R.id.tvSearchResultsTitle);
        tvResultCount = view.findViewById(R.id.tvResultCount);
        tvEmptyTitle = view.findViewById(R.id.tvSearchEmptyTitle);
        tvEmptyMessage = view.findViewById(R.id.tvSearchEmptyMessage);
        rvResults = view.findViewById(R.id.rvSearchResults);
        layoutEmpty = view.findViewById(R.id.layoutSearchEmpty);
        btnReset = view.findViewById(R.id.btnResetSearch);
        progress = view.findViewById(R.id.progressSearch);
        RecyclerView rvCategories = view.findViewById(R.id.rvSearchCategories);

        resultsAdapter = new RecipeAdapter(RecipeAdapter.Layout.LIST, new RecipeAdapter.Listener() {
            @Override
            public void onRecipeClick(Recipe recipe) {
                hideKeyboard();
                RecipeDetailActivity.start(requireContext(), recipe.getId());
            }

            @Override
            public void onFavoriteClick(Recipe recipe, int position) {
                boolean nowFavorite = db.toggleFavorite(session.getEmail(), recipe);
                recipe.setFavorite(nowFavorite);
                resultsAdapter.refreshItem(position);
                notifyFavoritesChanged();
            }
        });
        rvResults.setAdapter(resultsAdapter);

        categoryAdapter = new CategoryAdapter(category -> {
            handler.removeCallbacks(searchRunnable);
            loadResults();
        });
        rvCategories.setAdapter(categoryAdapter);

        rvResults.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
                    hideKeyboard();
                }
            }
        });

        etSearch.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                handler.removeCallbacks(searchRunnable);
                long delay = s.toString().trim().isEmpty() ? 0 : SEARCH_DELAY_MS;
                handler.postDelayed(searchRunnable, delay);
            }
        });

        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                handler.removeCallbacks(searchRunnable);
                hideKeyboard();
                loadResults();
                return true;
            }
            return false;
        });

        btnReset.setOnClickListener(v -> {
            if (errorState) {
                if (categoryAdapter.getItemCount() <= 1) {
                    loadCategories();
                }
                loadResults();
            } else {
                resetSearch();
            }
        });

        loadCategories();
        loadResults();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (isUiAlive()) {
            refreshFavoriteState();
        }
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!isUiAlive()) return;
        if (hidden) {
            hideKeyboard();
        } else {
            refreshFavoriteState();
        }
    }

    @Override
    public void onDestroyView() {
        handler.removeCallbacks(searchRunnable);
        if (api != null) {
            api.cancelSearch();
        }
        super.onDestroyView();
    }

    public void focusSearchInput() {
        if (!isUiAlive()) return;
        etSearch.post(() -> {
            if (!isUiAlive()) return;
            etSearch.requestFocus();
            InputMethodManager imm = (InputMethodManager)
                    requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.showSoftInput(etSearch, InputMethodManager.SHOW_IMPLICIT);
        });
    }

    private boolean isUiAlive() {
        return isAdded() && getView() != null;
    }

    private void notifyFavoritesChanged() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).refreshFavoritesBadge();
        }
    }

    private String currentKeyword() {
        return etSearch.getText() == null ? "" : etSearch.getText().toString().trim();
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

    private void loadResults() {
        if (!isUiAlive()) return;

        final int id = ++requestId;
        final String keyword = currentKeyword();
        final Category category = categoryAdapter.getSelectedCategory();

        api.cancelSearch();
        showLoading();
        updateTitle(keyword, category);

        ApiService.Callback<List<Recipe>> callback = new ApiService.Callback<List<Recipe>>() {
            @Override
            public void onSuccess(List<Recipe> result) {
                if (!isUiAlive() || id != requestId) return;
                List<Recipe> shown = result;
                if (!keyword.isEmpty() && !category.isAll()) {
                    shown = filterByCategory(result, category.getName());
                }
                showResults(shown);
            }

            @Override
            public void onError(String message) {
                if (!isUiAlive() || id != requestId) return;
                showError(message);
            }
        };

        if (!keyword.isEmpty()) {
            api.searchRecipes(keyword, callback);
        } else if (!category.isAll()) {
            api.getRecipesByCategory(category.getName(), callback);
        } else {
            api.getDiscoverRecipes(callback);
        }
    }

    private void resetSearch() {
        etSearch.setText("");
        handler.removeCallbacks(searchRunnable);
        categoryAdapter.selectAll();
        loadResults();
    }

    private List<Recipe> filterByCategory(List<Recipe> recipes, String categoryName) {
        List<Recipe> filtered = new ArrayList<>();
        for (Recipe recipe : recipes) {
            if (recipe.getCategory().equalsIgnoreCase(categoryName)) {
                filtered.add(recipe);
            }
        }
        return filtered;
    }

    private void updateTitle(String keyword, Category category) {
        if (!keyword.isEmpty()) {
            tvResultsTitle.setText(R.string.search_results_title);
        } else if (!category.isAll()) {
            tvResultsTitle.setText(getString(R.string.search_category_title, category.getName()));
        } else {
            tvResultsTitle.setText(R.string.search_title_browse);
        }
    }

    private void showLoading() {
        errorState = false;
        progress.setVisibility(View.VISIBLE);
        layoutEmpty.setVisibility(View.GONE);
        resultsAdapter.setRecipes(null);
        tvResultCount.setText("");
    }

    private void showResults(List<Recipe> recipes) {
        progress.setVisibility(View.GONE);
        applyFavorites(recipes);
        resultsAdapter.setRecipes(recipes);
        rvResults.scrollToPosition(0);
        tvResultCount.setText(getResources().getQuantityString(
                R.plurals.recipe_count, recipes.size(), recipes.size()));

        if (recipes.isEmpty()) {
            tvEmptyTitle.setText(R.string.search_empty_title);
            tvEmptyMessage.setText(R.string.search_empty_message);
            btnReset.setText(R.string.action_reset_search);
            layoutEmpty.setVisibility(View.VISIBLE);
        } else {
            layoutEmpty.setVisibility(View.GONE);
        }
    }

    private void showError(String message) {
        errorState = true;
        progress.setVisibility(View.GONE);
        tvResultCount.setText("");
        tvEmptyTitle.setText(R.string.search_error_title);
        tvEmptyMessage.setText(message);
        btnReset.setText(R.string.action_try_again);
        layoutEmpty.setVisibility(View.VISIBLE);
    }

    private void applyFavorites(List<Recipe> recipes) {
        Set<String> ids = db.getFavoriteIds(session.getEmail());
        for (Recipe recipe : recipes) {
            recipe.setFavorite(ids.contains(recipe.getId()));
        }
    }

    private void refreshFavoriteState() {
        if (resultsAdapter.getItemCount() == 0) return;
        applyFavorites(resultsAdapter.getItems());
        resultsAdapter.notifyDataSetChanged();
    }

    private void hideKeyboard() {
        View root = getView();
        if (root == null) return;
        InputMethodManager imm = (InputMethodManager)
                requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        imm.hideSoftInputFromWindow(root.getWindowToken(), 0);
        etSearch.clearFocus();
    }
}