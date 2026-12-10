package com.example.recipy.network;

import android.content.Context;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.NoConnectionError;
import com.android.volley.ParseError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.ServerError;
import com.android.volley.TimeoutError;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.example.recipy.model.Category;
import com.example.recipy.model.Recipe;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class ApiService {

    public interface Callback<T> {
        void onSuccess(T result);

        void onError(String message);
    }

    private interface JsonHandler {
        void handle(JSONObject json) throws JSONException;
    }

    private static final String BASE_URL = "https://www.themealdb.com/api/json/v1/1/";
    private static final String TAG_SEARCH = "tag_search";
    private static final String DISCOVER_LETTERS = "abcmpst";
    private static final int TIMEOUT_MS = 10000;
    private static final int MAX_INGREDIENTS = 20;

    private static final String MSG_NO_CONNECTION = "No internet connection. Please check your network.";
    private static final String MSG_TIMEOUT = "The connection timed out. Please try again.";
    private static final String MSG_SERVER = "The recipe server is having problems. Please try again later.";
    private static final String MSG_PARSE = "Received unexpected data from the server.";
    private static final String MSG_GENERIC = "Failed to load data. Please try again.";
    private static final String MSG_NOT_FOUND = "Recipe not found.";

    private static ApiService instance;

    private final RequestQueue queue;
    private final Random random = new Random();
    private final Map<String, List<Recipe>> searchCache = new HashMap<>();
    private final Map<String, List<Recipe>> categoryRecipesCache = new HashMap<>();
    private final Map<String, Recipe> detailCache = new HashMap<>();
    private List<Category> categoriesCache;

    public static synchronized ApiService getInstance(Context context) {
        if (instance == null) {
            instance = new ApiService(context.getApplicationContext());
        }
        return instance;
    }

    private ApiService(Context context) {
        queue = Volley.newRequestQueue(context);
    }

    public void searchRecipes(String keyword, Callback<List<Recipe>> callback) {
        queue.cancelAll(TAG_SEARCH);

        String trimmed = keyword == null ? "" : keyword.trim();
        if (trimmed.isEmpty()) {
            callback.onSuccess(new ArrayList<Recipe>());
            return;
        }

        String key = "s:" + trimmed.toLowerCase(Locale.ROOT);
        List<Recipe> cached = searchCache.get(key);
        if (cached != null) {
            callback.onSuccess(new ArrayList<>(cached));
            return;
        }

        get("search.php?s=" + encode(trimmed), TAG_SEARCH, json -> {
            List<Recipe> recipes = parseMeals(json, "");
            searchCache.put(key, recipes);
            cacheDetails(recipes);
            callback.onSuccess(new ArrayList<>(recipes));
        }, callback);
    }

    public void cancelSearch() {
        queue.cancelAll(TAG_SEARCH);
    }

    public void getDiscoverRecipes(Callback<List<Recipe>> callback) {
        char letter = DISCOVER_LETTERS.charAt(random.nextInt(DISCOVER_LETTERS.length()));
        String key = "f:" + letter;

        List<Recipe> cached = searchCache.get(key);
        if (cached != null) {
            callback.onSuccess(new ArrayList<>(cached));
            return;
        }

        get("search.php?f=" + letter, null, json -> {
            List<Recipe> recipes = parseMeals(json, "");
            searchCache.put(key, recipes);
            cacheDetails(recipes);
            callback.onSuccess(new ArrayList<>(recipes));
        }, callback);
    }

    public void getRecipeDetail(String mealId, Callback<Recipe> callback) {
        Recipe cached = detailCache.get(mealId);
        if (cached != null) {
            callback.onSuccess(cached);
            return;
        }

        get("lookup.php?i=" + encode(mealId), null, json -> {
            List<Recipe> recipes = parseMeals(json, "");
            if (recipes.isEmpty()) {
                callback.onError(MSG_NOT_FOUND);
                return;
            }
            cacheDetails(recipes);
            callback.onSuccess(recipes.get(0));
        }, callback);
    }

    public void getRandomRecipe(Callback<Recipe> callback) {
        get("random.php", null, json -> {
            List<Recipe> recipes = parseMeals(json, "");
            if (recipes.isEmpty()) {
                callback.onError(MSG_NOT_FOUND);
                return;
            }
            cacheDetails(recipes);
            callback.onSuccess(recipes.get(0));
        }, callback);
    }

    public void getCategories(Callback<List<Category>> callback) {
        if (categoriesCache != null) {
            callback.onSuccess(new ArrayList<>(categoriesCache));
            return;
        }

        get("categories.php", null, json -> {
            List<Category> categories = new ArrayList<>();
            categories.add(Category.all());

            JSONArray array = json.optJSONArray("categories");
            if (array != null) {
                for (int i = 0; i < array.length(); i++) {
                    JSONObject item = array.getJSONObject(i);
                    categories.add(new Category(
                            item.optString("idCategory"),
                            item.optString("strCategory"),
                            item.optString("strCategoryThumb")));
                }
            }

            categoriesCache = categories;
            callback.onSuccess(new ArrayList<>(categories));
        }, callback);
    }

    public void getRecipesByCategory(String category, Callback<List<Recipe>> callback) {
        List<Recipe> cached = categoryRecipesCache.get(category);
        if (cached != null) {
            callback.onSuccess(new ArrayList<>(cached));
            return;
        }

        get("filter.php?c=" + encode(category), null, json -> {
            List<Recipe> recipes = parseMeals(json, category);
            categoryRecipesCache.put(category, recipes);
            callback.onSuccess(new ArrayList<>(recipes));
        }, callback);
    }

    private void get(String path, String tag, JsonHandler handler, Callback<?> callback) {
        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                BASE_URL + path,
                null,
                response -> {
                    try {
                        handler.handle(response);
                    } catch (JSONException e) {
                        callback.onError(MSG_PARSE);
                    }
                },
                error -> callback.onError(describe(error)));

        request.setRetryPolicy(new DefaultRetryPolicy(TIMEOUT_MS, 1, 1f));
        if (tag != null) {
            request.setTag(tag);
        }
        queue.add(request);
    }

    private List<Recipe> parseMeals(JSONObject json, String fallbackCategory) throws JSONException {
        List<Recipe> recipes = new ArrayList<>();
        JSONArray meals = json.optJSONArray("meals");
        if (meals == null) {
            return recipes;
        }
        for (int i = 0; i < meals.length(); i++) {
            recipes.add(parseRecipe(meals.getJSONObject(i), fallbackCategory));
        }
        return recipes;
    }

    private Recipe parseRecipe(JSONObject obj, String fallbackCategory) {
        String category = obj.optString("strCategory", "");
        if (category.isEmpty() || "null".equalsIgnoreCase(category)) {
            category = fallbackCategory;
        }

        Recipe recipe = new Recipe(
                obj.optString("idMeal"),
                obj.optString("strMeal"),
                obj.optString("strMealThumb"),
                category);

        recipe.setArea(obj.optString("strArea"));
        recipe.setInstructions(obj.optString("strInstructions"));
        recipe.setYoutubeUrl(obj.optString("strYoutube"));

        for (int i = 1; i <= MAX_INGREDIENTS; i++) {
            recipe.addIngredient(
                    obj.optString("strIngredient" + i),
                    obj.optString("strMeasure" + i));
        }
        return recipe;
    }

    private void cacheDetails(List<Recipe> recipes) {
        for (Recipe recipe : recipes) {
            if (!recipe.getInstructions().isEmpty()) {
                detailCache.put(recipe.getId(), recipe);
            }
        }
    }

    private static String describe(VolleyError error) {
        if (error instanceof NoConnectionError) return MSG_NO_CONNECTION;
        if (error instanceof TimeoutError) return MSG_TIMEOUT;
        if (error instanceof ServerError) return MSG_SERVER;
        if (error instanceof ParseError) return MSG_PARSE;
        return MSG_GENERIC;
    }

    private static String encode(String value) {
        String trimmed = value == null ? "" : value.trim();
        try {
            return URLEncoder.encode(trimmed, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return trimmed;
        }
    }
}