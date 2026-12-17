package com.example.recipy.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.recipy.R;
import com.example.recipy.model.Category;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {

    public interface Listener {
        void onCategorySelected(Category category);
    }

    private final List<Category> items = new ArrayList<>();
    private final Listener listener;
    private int selectedPosition = 0;

    public CategoryAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setCategories(List<Category> categories) {
        items.clear();
        if (categories != null) {
            items.addAll(categories);
        }
        selectedPosition = 0;
        notifyDataSetChanged();
    }

    public Category getSelectedCategory() {
        if (items.isEmpty()) {
            return Category.all();
        }
        return items.get(selectedPosition);
    }

    public Category selectByName(String name) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getName().equalsIgnoreCase(name)) {
                updateSelection(i);
                return items.get(i);
            }
        }
        return null;
    }

    public int getSelectedPosition() {
        return selectedPosition;
    }

    public void selectAll() {
        updateSelection(0);
    }

    private void updateSelection(int newPosition) {
        if (newPosition == selectedPosition || newPosition < 0 || newPosition >= items.size()) {
            return;
        }
        int oldPosition = selectedPosition;
        selectedPosition = newPosition;
        notifyItemChanged(oldPosition);
        notifyItemChanged(newPosition);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category_chip, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position), position == selectedPosition);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {

        private final Chip chip;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            chip = itemView.findViewById(R.id.chipCategory);

            chip.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION) {
                    return;
                }
                if (position == selectedPosition) {
                    chip.setChecked(true);
                    return;
                }
                updateSelection(position);
                if (listener != null) {
                    listener.onCategorySelected(items.get(position));
                }
            });
        }

        void bind(Category category, boolean selected) {
            chip.setText(category.getName());
            chip.setChecked(selected);
        }
    }
}