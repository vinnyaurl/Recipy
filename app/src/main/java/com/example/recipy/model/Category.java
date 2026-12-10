package com.example.recipy.model;

public class Category {

    public static final String ALL_NAME = "All";

    private final String id;     // idCategory
    private final String name;   // strCategory
    private final String thumb;  // strCategoryThumb

    public Category(String id, String name, String thumb) {
        this.id = id == null ? "" : id;
        this.name = name == null ? "" : name;
        this.thumb = thumb == null ? "" : thumb;
    }

    public static Category all() {
        return new Category("", ALL_NAME, "");
    }

    public boolean isAll() { return ALL_NAME.equals(name); }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getThumb() { return thumb; }
}