package com.ahsan.adcraftai.adapters;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.ahsan.adcraftai.R;
import com.ahsan.adcraftai.data.DraftModel;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class SavedAdapter extends RecyclerView.Adapter<SavedAdapter.DraftViewHolder> {

    public interface OnDraftActionListener {
        void onOpenDetail(DraftModel draft);
        void onDeleteDraft(DraftModel draft, int position);
        void onTogglePin(DraftModel draft);
        void onSelectionChanged(int selectedCount);
    }

    private final List<DraftModel> draftList;
    private final OnDraftActionListener listener;
    private final Set<Integer> selectedIds = new HashSet<>();
    private boolean multiSelectMode = false;

    public SavedAdapter(List<DraftModel> draftList, OnDraftActionListener listener) {
        this.draftList = draftList;
        this.listener = listener;
    }

    public boolean isMultiSelectMode() {
        return multiSelectMode;
    }

    public Set<Integer> getSelectedIds() {
        return new HashSet<>(selectedIds);
    }

    public void exitMultiSelect() {
        multiSelectMode = false;
        selectedIds.clear();
        notifyDataSetChanged();
        listener.onSelectionChanged(0);
    }

    @NonNull
    @Override
    public DraftViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_saved_draft, parent, false);
        return new DraftViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DraftViewHolder holder, int position) {
        DraftModel draft = draftList.get(position);
        Context ctx = holder.itemView.getContext();

        // Entry subtle fade animation
        holder.itemView.setAlpha(0f);
        holder.itemView.animate().alpha(1f).setDuration(180).start();

        holder.tvTitle.setText(draft.getTitle());
        holder.tvCategory.setText(draft.getCategory());
        holder.tvDate.setText(formatRelativeDate(draft));

        // Clean plain-text preview for card (max 3 lines)
        String cleanPreview = draft.getContent().replaceAll("[#*`>]", "").trim();
        holder.tvContent.setText(cleanPreview);

        // Type-specific icon
        String cat = draft.getCategory();
        if ("Reel Script".equalsIgnoreCase(cat)) {
            holder.ivCategoryIcon.setImageResource(R.drawable.ic_tab_reel);
        } else if ("Ad Caption".equalsIgnoreCase(cat)) {
            holder.ivCategoryIcon.setImageResource(R.drawable.ic_tab_caption);
        } else if ("WhatsApp".equalsIgnoreCase(cat)) {
            holder.ivCategoryIcon.setImageResource(R.drawable.ic_tab_whatsapp);
        } else {
            holder.ivCategoryIcon.setImageResource(R.drawable.ic_nav_strategy);
        }

        // Pin visual state
        holder.btnPin.setColorFilter(ContextCompat.getColor(ctx,
                draft.isPinned() ? R.color.primary : R.color.text_hint));
        ViewCompat.setTooltipText(holder.btnPin, draft.isPinned() ? "Unpin" : "Pin to top");

        // Multi-select highlight
        boolean isSelected = selectedIds.contains(draft.getId());
        holder.cardRoot.setStrokeColor(ContextCompat.getColor(ctx,
                isSelected ? R.color.primary : R.color.border_light));
        holder.cardRoot.setStrokeWidth(isSelected ? 4 : 2);
        holder.cardRoot.setCardBackgroundColor(ContextCompat.getColor(ctx,
                isSelected ? R.color.primary_light : R.color.white));

        // Accessibility tooltips
        ViewCompat.setTooltipText(holder.btnCopy, "Copy");
        ViewCompat.setTooltipText(holder.btnShare, "Share");
        ViewCompat.setTooltipText(holder.btnDelete, "Delete");

        holder.cardRoot.setOnClickListener(v -> {
            if (multiSelectMode) {
                toggleSelection(draft.getId());
            } else {
                listener.onOpenDetail(draft);
            }
        });

        holder.cardRoot.setOnLongClickListener(v -> {
            if (!multiSelectMode) {
                multiSelectMode = true;
            }
            toggleSelection(draft.getId());
            return true;
        });

        holder.btnPin.setOnClickListener(v -> listener.onTogglePin(draft));

        holder.btnCopy.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newPlainText(draft.getTitle(), draft.getContent()));
            Toast.makeText(ctx, "Copied to clipboard", Toast.LENGTH_SHORT).show();
        });

        holder.btnShare.setOnClickListener(v -> {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_TEXT, draft.getContent());
            ctx.startActivity(Intent.createChooser(shareIntent, "Share via"));
        });

        holder.btnDelete.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onDeleteDraft(draft, pos);
            }
        });
    }

    private void toggleSelection(int id) {
        if (selectedIds.contains(id)) {
            selectedIds.remove(id);
        } else {
            selectedIds.add(id);
        }
        if (selectedIds.isEmpty()) {
            multiSelectMode = false;
        }
        notifyDataSetChanged();
        listener.onSelectionChanged(selectedIds.size());
    }

    private String formatRelativeDate(DraftModel draft) {
        long ts = draft.getCreatedAt();
        if (ts > 0) {
            String timePart = new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date(ts));
            if (DateUtils.isToday(ts)) {
                return "Today · " + timePart;
            }
            if (DateUtils.isToday(ts + DateUtils.DAY_IN_MILLIS)) {
                return "Yesterday · " + timePart;
            }
            String datePart = new SimpleDateFormat("dd MMM", Locale.getDefault()).format(new Date(ts));
            return datePart + " · " + timePart;
        }
        return draft.getCreatedDate() != null ? draft.getCreatedDate() : "";
    }

    @Override
    public int getItemCount() {
        return draftList.size();
    }

    static class DraftViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardRoot;
        ImageView ivCategoryIcon;
        TextView tvTitle, tvCategory, tvDate, tvContent;
        ImageButton btnPin, btnCopy, btnShare, btnDelete;

        DraftViewHolder(@NonNull View itemView) {
            super(itemView);
            cardRoot = itemView.findViewById(R.id.cardDraftRoot);
            ivCategoryIcon = itemView.findViewById(R.id.ivCategoryIcon);
            tvTitle = itemView.findViewById(R.id.tvDraftTitle);
            tvCategory = itemView.findViewById(R.id.tvDraftCategory);
            tvDate = itemView.findViewById(R.id.tvDraftDate);
            tvContent = itemView.findViewById(R.id.tvDraftContent);
            btnPin = itemView.findViewById(R.id.btnPinDraft);
            btnCopy = itemView.findViewById(R.id.btnVaultCopy);
            btnShare = itemView.findViewById(R.id.btnVaultShare);
            btnDelete = itemView.findViewById(R.id.btnVaultDelete);
        }
    }
}