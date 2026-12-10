package com.example.recipy.model;

import java.util.ArrayList;
import java.util.List;

public class Recipe {

    public static class Ingredient {
        private final String name;
        private final String measure;

        public Ingredient(String name, String measure) {
            this.name = clean(name);
            this.measure = clean(measure);
        }

        public String getName() { return name; }
        public String getMeasure() { return measure; }
    }

    private String id;
    private String name;
    private String thumb;
    private String category;
    private String area;
    private String instructions;
    private String youtubeUrl;
    private final List<Ingredient> ingredients = new ArrayList<>();

    private boolean favorite;

    public Recipe() { }

    public Recipe(String id, String name, String thumb, String category) {
        this.id = clean(id);
        this.name = clean(name);
        this.thumb = clean(thumb);
        this.category = clean(category);
    }


    public String getId() { return id; }
    public void setId(String id) { this.id = clean(id); }

    public String getName() { return name; }
    public void setName(String name) { this.name = clean(name); }

    public String getThumb() { return thumb; }
    public void setThumb(String thumb) { this.thumb = clean(thumb); }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = clean(category); }

    public String getArea() { return area == null ? "" : area; }
    public void setArea(String area) { this.area = clean(area); }

    public String getInstructions() { return instructions == null ? "" : instructions; }
    public void setInstructions(String instructions) { this.instructions = clean(instructions); }

    public String getYoutubeUrl() { return youtubeUrl == null ? "" : youtubeUrl; }
    public void setYoutubeUrl(String youtubeUrl) { this.youtubeUrl = clean(youtubeUrl); }

    public List<Ingredient> getIngredients() { return ingredients; }
    public void addIngredient(String name, String measure) {
        if (clean(name).isEmpty()) return;
        ingredients.add(new Ingredient(name, measure));
    }

    public boolean isFavorite() { return favorite; }
    public void setFavorite(boolean favorite) { this.favorite = favorite; }


    public boolean hasArea() { return !getArea().isEmpty(); }
    public boolean hasCategory() { return category != null && !category.isEmpty(); }
    public boolean hasYoutube() { return !getYoutubeUrl().isEmpty(); }

    public String getMeta() {
        StringBuilder sb = new StringBuilder();
        if (hasCategory()) sb.append(category);
        if (hasArea()) {
            if (sb.length() > 0) sb.append(" • ");
            sb.append(area);
        }
        return sb.toString();
    }

    public List<String> getInstructionSteps() {
        List<String> steps = new ArrayList<>();
        String text = getInstructions();
        if (text.isEmpty()) return steps;

        for (String line : text.split("\\r?\\n")) {
            String s = line.trim();
            if (s.isEmpty()) continue;
            if (s.matches("(?i)^step\\s*\\d+\\.?$")) continue;
            s = s.replaceFirst("^\\d+[.)]\\s*", "");
            if (!s.isEmpty()) steps.add(s);
        }
        return steps;
    }

    static String clean(String value) {
        if (value == null) return "";
        String v = value.trim();
        return v.equalsIgnoreCase("null") ? "" : v;
    }
}