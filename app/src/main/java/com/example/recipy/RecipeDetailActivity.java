package com.example.recipy;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.widget.NestedScrollView;

import com.example.recipy.util.InsetsHelper;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.recipy.adapter.IngredientAdapter;
import com.example.recipy.adapter.InstructionAdapter;
import com.example.recipy.database.DatabaseHelper;
import com.example.recipy.database.SessionManager;
import com.example.recipy.model.Recipe;
import com.example.recipy.network.ApiService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import java.util.List;
import android.view.ViewGroup;

public class RecipeDetailActivity extends AppCompatActivity {

    public static final String EXTRA_MEAL_ID = "extra_meal_id";

    private static final float DISABLED_ALPHA = 0.5f;

    private ApiService api;
    private DatabaseHelper db;
    private SessionManager session;

    private IngredientAdapter ingredientAdapter;
    private InstructionAdapter instructionAdapter;

    private View scrollDetail;
    private ImageView imgHero;
    private TextView tvCategory;
    private TextView tvArea;
    private TextView tvName;
    private TextView tvIngredientCount;
    private TextView tvMessage;
    private View layoutIngredientsHeader;
    private View cardIngredients;
    private View layoutInstructionsHeader;
    private RecyclerView rvInstructions;
    private MaterialButton btnWatchYoutube;
    private ImageButton btnFavorite;
    private CircularProgressIndicator progress;

    private String mealId;
    private Recipe recipe;
    private WindowInsetsControllerCompat insetsController;
    private int statusBarTop = 0;

    public static void start(Context context, String mealId) {
        Intent intent = new Intent(context, RecipeDetailActivity.class);
        intent.putExtra(EXTRA_MEAL_ID, mealId);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        InsetsHelper.enableEdgeToEdge(this);

        mealId = getIntent().getStringExtra(EXTRA_MEAL_ID);
        if (mealId == null || mealId.isEmpty()) {
            finish();
            return;
        }

        setContentView(R.layout.activity_recipe_detail);

        api = ApiService.getInstance(this);
        db = DatabaseHelper.getInstance(this);
        session = new SessionManager(this);

        scrollDetail = findViewById(R.id.scrollDetail);
        imgHero = findViewById(R.id.imgRecipeHero);
        tvCategory = findViewById(R.id.tvRecipeCategory);
        tvArea = findViewById(R.id.tvRecipeArea);
        tvName = findViewById(R.id.tvRecipeName);
        tvIngredientCount = findViewById(R.id.tvIngredientCount);
        tvMessage = findViewById(R.id.tvDetailMessage);
        layoutIngredientsHeader = findViewById(R.id.layoutIngredientsHeader);
        cardIngredients = findViewById(R.id.cardIngredients);
        layoutInstructionsHeader = findViewById(R.id.layoutInstructionsHeader);
        rvInstructions = findViewById(R.id.rvInstructions);
        btnWatchYoutube = findViewById(R.id.btnWatchYoutube);
        btnFavorite = findViewById(R.id.btnDetailFavorite);
        progress = findViewById(R.id.progressDetail);
        ImageButton btnBack = findViewById(R.id.btnDetailBack);
        RecyclerView rvIngredients = findViewById(R.id.rvIngredients);

        ingredientAdapter = new IngredientAdapter();
        instructionAdapter = new InstructionAdapter();
        rvIngredients.setAdapter(ingredientAdapter);
        rvInstructions.setAdapter(instructionAdapter);

        btnBack.setOnClickListener(v -> finish());
        btnFavorite.setOnClickListener(v -> toggleFavorite());
        btnWatchYoutube.setOnClickListener(v -> openYoutube());
        tvMessage.setOnClickListener(v -> loadRecipe());
        insetsController = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(false);
        applyWindowInsets(btnBack);
        loadRecipe();
    }

    private boolean isUiGone() {
        return isFinishing() || isDestroyed();
    }

    private void loadRecipe() {
        progress.setVisibility(View.VISIBLE);
        tvMessage.setVisibility(View.GONE);
        scrollDetail.setVisibility(View.INVISIBLE);
        setFavoriteEnabled(false);

        api.getRecipeDetail(mealId, new ApiService.Callback<Recipe>() {
            @Override
            public void onSuccess(Recipe result) {
                if (isUiGone()) return;
                progress.setVisibility(View.GONE);

                recipe = result;
                recipe.setFavorite(db.isFavorite(session.getEmail(), recipe.getId()));

                bindRecipe(recipe);
                scrollDetail.setVisibility(View.VISIBLE);
                setFavoriteEnabled(true);
            }

            @Override
            public void onError(String message) {
                if (isUiGone()) return;
                progress.setVisibility(View.GONE);
                tvMessage.setText(message + "\n" + getString(R.string.message_tap_retry));
                tvMessage.setVisibility(View.VISIBLE);
            }
        });
    }

    private void bindRecipe(Recipe recipe) {
        if (recipe.getThumb().isEmpty()) {
            Glide.with(imgHero).clear(imgHero);
            imgHero.setImageDrawable(null);
        } else {
            Glide.with(imgHero)
                    .load(recipe.getThumb())
                    .centerCrop()
                    .into(imgHero);
        }

        tvName.setText(recipe.getName());

        if (recipe.hasCategory()) {
            tvCategory.setText(recipe.getCategory());
            tvCategory.setVisibility(View.VISIBLE);
        } else {
            tvCategory.setVisibility(View.GONE);
        }

        if (recipe.hasArea()) {
            tvArea.setText(recipe.getArea());
            tvArea.setVisibility(View.VISIBLE);
        } else {
            tvArea.setVisibility(View.GONE);
        }

        List<Recipe.Ingredient> ingredients = recipe.getIngredients();
        ingredientAdapter.setIngredients(ingredients);
        int ingredientVisibility = ingredients.isEmpty() ? View.GONE : View.VISIBLE;
        layoutIngredientsHeader.setVisibility(ingredientVisibility);
        cardIngredients.setVisibility(ingredientVisibility);
        tvIngredientCount.setText(getResources().getQuantityString(
                R.plurals.ingredient_count, ingredients.size(), ingredients.size()));

        List<String> steps = recipe.getInstructionSteps();
        instructionAdapter.setSteps(steps);
        int stepsVisibility = steps.isEmpty() ? View.GONE : View.VISIBLE;
        layoutInstructionsHeader.setVisibility(stepsVisibility);
        rvInstructions.setVisibility(stepsVisibility);

        btnWatchYoutube.setVisibility(recipe.hasYoutube() ? View.VISIBLE : View.GONE);

        btnFavorite.setSelected(recipe.isFavorite());
    }

    private void toggleFavorite() {
        if (recipe == null) return;

        boolean nowFavorite = db.toggleFavorite(session.getEmail(), recipe);
        recipe.setFavorite(nowFavorite);
        btnFavorite.setSelected(nowFavorite);

        Toast.makeText(this,
                nowFavorite ? R.string.toast_added_favorite : R.string.toast_removed_favorite,
                Toast.LENGTH_SHORT).show();
    }

    private void setFavoriteEnabled(boolean enabled) {
        btnFavorite.setEnabled(enabled);
        btnFavorite.setAlpha(enabled ? 1f : DISABLED_ALPHA);
    }

    private void openYoutube() {
        if (recipe == null || !recipe.hasYoutube()) return;

        String url = recipe.getYoutubeUrl();
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
        }

        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.error_open_youtube, Toast.LENGTH_SHORT).show();
        }
    }

    private void applyWindowInsets(ImageButton btnBack) {
        final View root = findViewById(R.id.rootDetail);
        final View content = findViewById(R.id.layoutDetailContent);
        final NestedScrollView scrollView = findViewById(R.id.scrollDetail);

        final int baseMargin = getResources().getDimensionPixelSize(R.dimen.rf_space_lg);
        final int contentLeft = content.getPaddingLeft();
        final int contentTop = content.getPaddingTop();
        final int contentRight = content.getPaddingRight();
        final int contentBottom = content.getPaddingBottom();
        final int heroVisibleHeight = getResources().getDimensionPixelSize(R.dimen.rf_detail_hero_height)
                - getResources().getDimensionPixelSize(R.dimen.rf_detail_sheet_overlap);

        scrollView.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener)
                (v, scrollX, scrollY, oldScrollX, oldScrollY) ->
                        updateStatusBarIcons(scrollY, heroVisibleHeight));

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            statusBarTop = bars.top;

            setMargins(btnBack, baseMargin + bars.left, baseMargin + bars.top, 0);
            setMargins(btnFavorite, 0, baseMargin + bars.top, baseMargin + bars.right);
            content.setPadding(contentLeft + bars.left, contentTop,
                    contentRight + bars.right, contentBottom + bars.bottom);

            updateStatusBarIcons(scrollView.getScrollY(), heroVisibleHeight);
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(root);
    }

    private void updateStatusBarIcons(int scrollY, int heroVisibleHeight) {
        boolean overContent = scrollY >= heroVisibleHeight - statusBarTop;
        insetsController.setAppearanceLightStatusBars(overContent);
    }

    private void setMargins(View view, int start, int top, int end) {
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        params.setMarginStart(start);
        params.topMargin = top;
        params.setMarginEnd(end);
        view.setLayoutParams(params);
    }
}