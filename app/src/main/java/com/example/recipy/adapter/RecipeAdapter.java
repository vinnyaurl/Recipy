package com.example.recipy.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.example.recipy.R;
import com.example.recipy.model.Recipe;

import java.util.ArrayList;
import java.util.List;

public class RecipeAdapter extends RecyclerView.Adapter<RecipeAdapter.ViewHolder> {

    public enum Layout {
        GRID,
        LIST
    }

    public interface Listener {
        void onRecipeClick(Recipe recipe);

        void onFavoriteClick(Recipe recipe, int position);
    }

    private final List<Recipe> items = new ArrayList<>();
    private final Layout layout;
    private final Listener listener;

    public RecipeAdapter(Layout layout, Listener listener) {
        this.layout = layout;
        this.listener = listener;
    }

    public void setRecipes(List<Recipe> recipes) {
        items.clear();
        if (recipes != null) {
            items.addAll(recipes);
        }
        notifyDataSetChanged();
    }

    public Recipe getItem(int position) {
        return items.get(position);
    }

    public List<Recipe> getItems() {
        return items;
    }

    public void refreshItem(int position) {
        if (position >= 0 && position < items.size()) {
            notifyItemChanged(position);
        }
    }

    public void removeAt(int position) {
        if (position >= 0 && position < items.size()) {
            items.remove(position);
            notifyItemRemoved(position);
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layoutRes = layout == Layout.GRID ? R.layout.item_recipe_card : R.layout.item_recipe_list;
        View view = LayoutInflater.from(parent.getContext()).inflate(layoutRes, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {

        private final ImageView image;
        private final TextView name;
        private final TextView meta;
        private final ImageButton favorite;

        ViewHolder(@NonNull View itemView) {
            super(itemView);

            ImageView foundImage = itemView.findViewById(R.id.imgRecipe);
            if (foundImage == null) {
                foundImage = itemView.findViewById(R.id.imgRecipeThumb);
            }
            image = foundImage;
            name = itemView.findViewById(R.id.tvRecipeName);
            meta = itemView.findViewById(R.id.tvRecipeMeta);
            favorite = itemView.findViewById(R.id.btnFavorite);

            itemView.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener.onRecipeClick(items.get(position));
                }
            });

            favorite.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener.onFavoriteClick(items.get(position), position);
                }
            });
        }

        void bind(Recipe recipe) {
            name.setText(recipe.getName());

            String metaText = recipe.getMeta();
            if (metaText.isEmpty()) {
                metaText = itemView.getContext().getString(R.string.recipe_meta_fallback);
            }
            meta.setText(metaText);

            favorite.setSelected(recipe.isFavorite());

            String url = recipe.getThumb();
            if (url == null || url.isEmpty()) {
                Glide.with(image).clear(image);
                image.setImageDrawable(null);
            } else {
                Glide.with(image)
                        .load(url)
                        .centerCrop()
                        .transition(DrawableTransitionOptions.withCrossFade())
                        .into(image);
            }
        }
    }
}