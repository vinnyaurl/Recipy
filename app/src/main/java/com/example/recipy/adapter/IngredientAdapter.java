package com.example.recipy.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.recipy.R;
import com.example.recipy.model.Recipe;
import com.google.android.material.checkbox.MaterialCheckBox;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class IngredientAdapter extends RecyclerView.Adapter<IngredientAdapter.ViewHolder> {

    private final List<Recipe.Ingredient> items = new ArrayList<>();
    private final Set<Integer> checkedPositions = new HashSet<>();

    public void setIngredients(List<Recipe.Ingredient> ingredients) {
        items.clear();
        checkedPositions.clear();
        if (ingredients != null) {
            items.addAll(ingredients);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_ingredient, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position), position == items.size() - 1);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {

        private final MaterialCheckBox checkBox;
        private final TextView name;
        private final TextView measure;
        private final View divider;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            checkBox = itemView.findViewById(R.id.cbIngredient);
            name = itemView.findViewById(R.id.tvIngredientName);
            measure = itemView.findViewById(R.id.tvIngredientMeasure);
            divider = itemView.findViewById(R.id.viewIngredientDivider);

            itemView.setOnClickListener(v -> checkBox.toggle());
        }

        void bind(Recipe.Ingredient ingredient, boolean isLast) {
            name.setText(ingredient.getName());
            measure.setText(ingredient.getMeasure());
            divider.setVisibility(isLast ? View.GONE : View.VISIBLE);

            checkBox.setOnCheckedChangeListener(null);
            checkBox.setChecked(checkedPositions.contains(getBindingAdapterPosition()));
            checkBox.setOnCheckedChangeListener((button, isChecked) -> {
                int position = getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION) {
                    return;
                }
                if (isChecked) {
                    checkedPositions.add(position);
                } else {
                    checkedPositions.remove(position);
                }
            });
        }
    }
}