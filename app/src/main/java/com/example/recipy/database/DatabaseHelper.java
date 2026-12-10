package com.example.recipy.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.recipy.model.Recipe;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "recipe_finder.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE_USERS = "users";
    private static final String COL_USER_ID = "id";
    private static final String COL_USER_NAME = "name";
    private static final String COL_USER_EMAIL = "email";
    private static final String COL_USER_PASSWORD = "password";

    private static final String TABLE_FAVORITES = "favorites";
    private static final String COL_FAV_ID = "id";
    private static final String COL_FAV_USER_EMAIL = "user_email";
    private static final String COL_FAV_MEAL_ID = "meal_id";
    private static final String COL_FAV_MEAL_NAME = "meal_name";
    private static final String COL_FAV_MEAL_THUMB = "meal_thumb";
    private static final String COL_FAV_CATEGORY = "category";

    public static final int REGISTER_OK = 0;
    public static final int REGISTER_EMAIL_TAKEN = 1;
    public static final int REGISTER_ERROR = 2;

    public static final int LOGIN_OK = 0;
    public static final int LOGIN_NO_ACCOUNT = 1;
    public static final int LOGIN_WRONG_PASSWORD = 2;

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_USERS + " ("
                + COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USER_NAME + " TEXT NOT NULL, "
                + COL_USER_EMAIL + " TEXT NOT NULL UNIQUE, "
                + COL_USER_PASSWORD + " TEXT NOT NULL)");

        // UNIQUE(user_email, meal_id): satu resep hanya sekali per user
        db.execSQL("CREATE TABLE " + TABLE_FAVORITES + " ("
                + COL_FAV_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_FAV_USER_EMAIL + " TEXT NOT NULL, "
                + COL_FAV_MEAL_ID + " TEXT NOT NULL, "
                + COL_FAV_MEAL_NAME + " TEXT, "
                + COL_FAV_MEAL_THUMB + " TEXT, "
                + COL_FAV_CATEGORY + " TEXT, "
                + "UNIQUE(" + COL_FAV_USER_EMAIL + ", " + COL_FAV_MEAL_ID + "))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_FAVORITES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public boolean isEmailRegistered(String email) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_USERS, new String[]{COL_USER_ID},
                COL_USER_EMAIL + "=?", new String[]{normalizeEmail(email)},
                null, null, null)) {
            return c.moveToFirst();
        }
    }

    public int registerUser(String name, String email, String password) {
        String cleanEmail = normalizeEmail(email);
        if (isEmailRegistered(cleanEmail)) return REGISTER_EMAIL_TAKEN;

        ContentValues values = new ContentValues();
        values.put(COL_USER_NAME, name.trim());
        values.put(COL_USER_EMAIL, cleanEmail);
        values.put(COL_USER_PASSWORD, password);

        long rowId = getWritableDatabase().insert(TABLE_USERS, null, values);
        return rowId == -1 ? REGISTER_ERROR : REGISTER_OK;
    }

    public int login(String email, String password) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_USERS, new String[]{COL_USER_PASSWORD},
                COL_USER_EMAIL + "=?", new String[]{normalizeEmail(email)},
                null, null, null)) {
            if (!c.moveToFirst()) return LOGIN_NO_ACCOUNT;
            return c.getString(0).equals(password) ? LOGIN_OK : LOGIN_WRONG_PASSWORD;
        }
    }

    public String getUserName(String email) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_USERS, new String[]{COL_USER_NAME},
                COL_USER_EMAIL + "=?", new String[]{normalizeEmail(email)},
                null, null, null)) {
            return c.moveToFirst() ? c.getString(0) : "";
        }
    }


    public boolean isFavorite(String userEmail, String mealId) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_FAVORITES, new String[]{COL_FAV_ID},
                COL_FAV_USER_EMAIL + "=? AND " + COL_FAV_MEAL_ID + "=?",
                new String[]{normalizeEmail(userEmail), mealId},
                null, null, null)) {
            return c.moveToFirst();
        }
    }

    public boolean addFavorite(String userEmail, Recipe recipe) {
        ContentValues values = new ContentValues();
        values.put(COL_FAV_USER_EMAIL, normalizeEmail(userEmail));
        values.put(COL_FAV_MEAL_ID, recipe.getId());
        values.put(COL_FAV_MEAL_NAME, recipe.getName());
        values.put(COL_FAV_MEAL_THUMB, recipe.getThumb());
        values.put(COL_FAV_CATEGORY, recipe.getCategory());

        long rowId = getWritableDatabase().insertWithOnConflict(
                TABLE_FAVORITES, null, values, SQLiteDatabase.CONFLICT_IGNORE);
        return rowId != -1;
    }

    public boolean removeFavorite(String userEmail, String mealId) {
        int rows = getWritableDatabase().delete(TABLE_FAVORITES,
                COL_FAV_USER_EMAIL + "=? AND " + COL_FAV_MEAL_ID + "=?",
                new String[]{normalizeEmail(userEmail), mealId});
        return rows > 0;
    }

    public boolean toggleFavorite(String userEmail, Recipe recipe) {
        if (isFavorite(userEmail, recipe.getId())) {
            removeFavorite(userEmail, recipe.getId());
            return false;
        }
        addFavorite(userEmail, recipe);
        return true;
    }

    public List<Recipe> getFavorites(String userEmail) {
        List<Recipe> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_FAVORITES,
                new String[]{COL_FAV_MEAL_ID, COL_FAV_MEAL_NAME, COL_FAV_MEAL_THUMB, COL_FAV_CATEGORY},
                COL_FAV_USER_EMAIL + "=?", new String[]{normalizeEmail(userEmail)},
                null, null, COL_FAV_ID + " DESC")) {
            while (c.moveToNext()) {
                Recipe r = new Recipe(c.getString(0), c.getString(1), c.getString(2), c.getString(3));
                r.setFavorite(true);
                list.add(r);
            }
        }
        return list;
    }

    public Set<String> getFavoriteIds(String userEmail) {
        Set<String> ids = new HashSet<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_FAVORITES, new String[]{COL_FAV_MEAL_ID},
                COL_FAV_USER_EMAIL + "=?", new String[]{normalizeEmail(userEmail)},
                null, null, null)) {
            while (c.moveToNext()) ids.add(c.getString(0));
        }
        return ids;
    }

    public int getFavoriteCount(String userEmail) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_FAVORITES
                        + " WHERE " + COL_FAV_USER_EMAIL + "=?",
                new String[]{normalizeEmail(userEmail)})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }
}