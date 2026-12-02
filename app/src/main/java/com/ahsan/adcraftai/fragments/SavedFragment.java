package com.ahsan.adcraftai.fragments;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.ahsan.adcraftai.R;
import com.ahsan.adcraftai.activities.MainActivity;
import com.ahsan.adcraftai.adapters.SavedAdapter;
import com.ahsan.adcraftai.data.DatabaseHelper;
import com.ahsan.adcraftai.data.DraftModel;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.noties.markwon.Markwon;

public class SavedFragment extends Fragment implements SavedAdapter.OnDraftActionListener {

    private RecyclerView recyclerSaved;
    private LinearLayout layoutEmptyVault, layoutMultiSelectBar;
    private TextView tvEmptyVaultTitle, tvEmptyVaultSubtitle, tvSelectedCount;
    private MaterialButton btnGoToStudio;
    private EditText etSearchSaved;
    private ImageButton btnClearSearch, btnSortSaved;
    private Chip chipAll, chipReel, chipCaption, chipWhatsapp, chipStrategy;

    private DatabaseHelper dbHelper;
    private SavedAdapter adapter;
    private final List<DraftModel> draftList = new ArrayList<>();

    private String selectedCategory = "All";
    private String searchQuery = "";
    private boolean newestFirst = true;

    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_saved, container, false);

        dbHelper = new DatabaseHelper(requireContext());

        // Clear unseen badge immediately when user opens Saved Vault
        dbHelper.clearUnseenCount();
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).updateSavedBadge();
        }

        recyclerSaved = view.findViewById(R.id.recyclerSaved);
        layoutEmptyVault = view.findViewById(R.id.layoutEmptyVault);
        layoutMultiSelectBar = view.findViewById(R.id.layoutMultiSelectBar);
        tvEmptyVaultTitle = view.findViewById(R.id.tvEmptyVaultTitle);
        tvEmptyVaultSubtitle = view.findViewById(R.id.tvEmptyVaultSubtitle);
        tvSelectedCount = view.findViewById(R.id.tvSelectedCount);
        btnGoToStudio = view.findViewById(R.id.btnGoToStudio);

        etSearchSaved = view.findViewById(R.id.etSearchSaved);
        btnClearSearch = view.findViewById(R.id.btnClearSearch);
        btnSortSaved = view.findViewById(R.id.btnSortSaved);

        ChipGroup chipGroupFilter = view.findViewById(R.id.chipGroupFilter);
        chipAll = view.findViewById(R.id.chipAll);
        chipReel = view.findViewById(R.id.chipReel);
        chipCaption = view.findViewById(R.id.chipCaption);
        chipWhatsapp = view.findViewById(R.id.chipWhatsapp);
        chipStrategy = view.findViewById(R.id.chipStrategy);

        recyclerSaved.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new SavedAdapter(draftList, this);
        recyclerSaved.setAdapter(adapter);

        attachSwipeToDelete();
        refreshVault();

        // 300ms Debounced Live Search
        etSearchSaved.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnClearSearch.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                if (searchRunnable != null) searchHandler.removeCallbacks(searchRunnable);
                searchRunnable = () -> {
                    searchQuery = s.toString();
                    loadDraftsOnly();
                };
                searchHandler.postDelayed(searchRunnable, 300);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnClearSearch.setOnClickListener(v -> {
            etSearchSaved.setText("");
            searchQuery = "";
            loadDraftsOnly();
        });

        // Sort Popup Menu (Newest first / Oldest first)
        btnSortSaved.setOnClickListener(v -> {
            android.widget.PopupMenu popup = new android.widget.PopupMenu(requireContext(), v);
            popup.getMenu().add(0, 1, 0, (newestFirst ? "✓ " : "") + "Newest first");
            popup.getMenu().add(0, 2, 1, (!newestFirst ? "✓ " : "") + "Oldest first");
            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == 1) {
                    newestFirst = true;
                } else if (item.getItemId() == 2) {
                    newestFirst = false;
                }
                loadDraftsOnly();
                return true;
            });
            popup.show();
        });

        // Category Filter Chips
        chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipAll) selectedCategory = "All";
            else if (id == R.id.chipReel) selectedCategory = "Reel Script";
            else if (id == R.id.chipCaption) selectedCategory = "Ad Caption";
            else if (id == R.id.chipWhatsapp) selectedCategory = "WhatsApp";
            else if (id == R.id.chipStrategy) selectedCategory = "Strategy Note";
            loadDraftsOnly();
        });

        btnGoToStudio.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchToTab(R.id.nav_tools);
            }
        });

        // Multi-Select Bulk Actions
        view.findViewById(R.id.btnCancelMultiSelect).setOnClickListener(v -> adapter.exitMultiSelect());

        view.findViewById(R.id.btnBulkShare).setOnClickListener(v -> {
            Set<Integer> ids = adapter.getSelectedIds();
            StringBuilder combined = new StringBuilder();
            for (DraftModel d : draftList) {
                if (ids.contains(d.getId())) {
                    combined.append(d.getTitle()).append("\n").append(d.getContent()).append("\n\n---\n\n");
                }
            }
            adapter.exitMultiSelect();
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_TEXT, combined.toString().trim());
            startActivity(Intent.createChooser(share, "Share selected items"));
        });

        view.findViewById(R.id.btnBulkDelete).setOnClickListener(v -> {
            Set<Integer> ids = adapter.getSelectedIds();
            List<DraftModel> deletedBackup = new ArrayList<>();
            for (DraftModel d : draftList) {
                if (ids.contains(d.getId())) {
                    deletedBackup.add(d);
                    dbHelper.deleteDraft(d.getId());
                }
            }
            adapter.exitMultiSelect();
            refreshVault();

            Snackbar.make(recyclerSaved, deletedBackup.size() + " items deleted", 5000)
                    .setAction("Undo", undoView -> {
                        for (DraftModel d : deletedBackup) {
                            dbHelper.restoreDraft(d);
                        }
                        refreshVault();
                    })
                    .show();
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (dbHelper != null) {
            dbHelper.clearUnseenCount();
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).updateSavedBadge();
            }
            refreshVault();
        }
    }

    private void refreshVault() {
        updateChipCounts();
        loadDraftsOnly();
    }

    private int getCountSafe(Map<String, Integer> map, String key) {
        Integer val = map.get(key);
        return val != null ? val : 0;
    }

    private void updateChipCounts() {
        Map<String, Integer> counts = dbHelper.getCategoryCounts();
        int allCount = getCountSafe(counts, "All");
        int reelCount = getCountSafe(counts, "Reel Script");
        int captionCount = getCountSafe(counts, "Ad Caption");
        int waCount = getCountSafe(counts, "WhatsApp");
        int strategyCount = getCountSafe(counts, "Strategy Note");

        chipAll.setText(allCount > 0 ? "All " + allCount : "All");
        chipReel.setText(reelCount > 0 ? "Reel Script " + reelCount : "Reel Script");
        chipCaption.setText(captionCount > 0 ? "Ad Caption " + captionCount : "Ad Caption");
        chipWhatsapp.setText(waCount > 0 ? "WhatsApp " + waCount : "WhatsApp");
        chipStrategy.setText(strategyCount > 0 ? "Strategy Note " + strategyCount : "Strategy Note");
    }

    private void loadDraftsOnly() {
        draftList.clear();
        draftList.addAll(dbHelper.getAllDrafts(selectedCategory, searchQuery, newestFirst));
        adapter.notifyDataSetChanged();

        if (draftList.isEmpty()) {
            recyclerSaved.setVisibility(View.GONE);
            layoutEmptyVault.setVisibility(View.VISIBLE);
            if (!searchQuery.trim().isEmpty()) {
                tvEmptyVaultTitle.setText("No results found");
                tvEmptyVaultSubtitle.setText("Try searching with a different keyword.");
                btnGoToStudio.setVisibility(View.GONE);
            } else {
                tvEmptyVaultTitle.setText("Nothing saved yet");
                tvEmptyVaultSubtitle.setText("Generate content in AI Studio and save it here.");
                btnGoToStudio.setVisibility(View.VISIBLE);
            }
        } else {
            recyclerSaved.setVisibility(View.VISIBLE);
            layoutEmptyVault.setVisibility(View.GONE);
        }
    }

    private void attachSwipeToDelete() {
        ItemTouchHelper.SimpleCallback swipeCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int pos = viewHolder.getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && pos < draftList.size()) {
                    onDeleteDraft(draftList.get(pos), pos);
                }
            }

            @Override
            public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                    float dX, float dY, int actionState, boolean isCurrentlyActive) {
                View itemView = vh.itemView;
                if (dX < 0) {
                    Paint paint = new Paint();
                    paint.setColor(Color.parseColor("#FEE2E2"));
                    RectF bg = new RectF(itemView.getRight() + dX, itemView.getTop(), itemView.getRight(), itemView.getBottom() - 12);
                    c.drawRoundRect(bg, 32f, 32f, paint);

                    Drawable icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_delete_outline);
                    if (icon != null) {
                        int margin = (itemView.getHeight() - icon.getIntrinsicHeight()) / 2;
                        int top = itemView.getTop() + margin - 6;
                        int bottom = top + icon.getIntrinsicHeight();
                        int right = itemView.getRight() - 48;
                        int left = right - icon.getIntrinsicWidth();
                        icon.setBounds(left, top, right, bottom);
                        icon.draw(c);
                    }
                }
                super.onChildDraw(c, rv, vh, dX, dY, actionState, isCurrentlyActive);
            }
        };
        new ItemTouchHelper(swipeCallback).attachToRecyclerView(recyclerSaved);
    }

    @Override
    public void onOpenDetail(DraftModel draft) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View sheetView = LayoutInflater.from(requireContext()).inflate(R.layout.bottom_sheet_draft_detail, null);
        dialog.setContentView(sheetView);

        TextView badge = sheetView.findViewById(R.id.sheetCategoryBadge);
        TextView date = sheetView.findViewById(R.id.sheetDate);
        TextView titleView = sheetView.findViewById(R.id.sheetTitleView);
        EditText titleEdit = sheetView.findViewById(R.id.sheetTitleEdit);
        TextView contentView = sheetView.findViewById(R.id.sheetContentView);
        EditText contentEdit = sheetView.findViewById(R.id.sheetContentEdit);
        MaterialButton btnEdit = sheetView.findViewById(R.id.btnSheetEdit);

        badge.setText(draft.getCategory());
        if (draft.getCreatedAt() > 0) {
            String fullDateTime = new java.text.SimpleDateFormat("dd MMM yyyy · hh:mm a", java.util.Locale.getDefault())
                    .format(new java.util.Date(draft.getCreatedAt()));
            date.setText(fullDateTime);
        } else {
            date.setText(draft.getCreatedDate());
        }
        titleView.setText(draft.getTitle());
        titleEdit.setText(draft.getTitle());
        contentEdit.setText(draft.getContent());

        Markwon markwon = Markwon.create(requireContext());
        markwon.setMarkdown(contentView, draft.getContent());

        final boolean[] isEditing = {false};

        sheetView.findViewById(R.id.btnCloseSheet).setOnClickListener(v -> dialog.dismiss());

        btnEdit.setOnClickListener(v -> {
            if (!isEditing[0]) {
                isEditing[0] = true;
                titleView.setVisibility(View.GONE);
                contentView.setVisibility(View.GONE);
                titleEdit.setVisibility(View.VISIBLE);
                contentEdit.setVisibility(View.VISIBLE);
                btnEdit.setText("Save");
            } else {
                String updatedTitle = titleEdit.getText().toString().trim();
                String updatedContent = contentEdit.getText().toString().trim();
                if (!updatedContent.isEmpty()) {
                    dbHelper.updateDraft(draft.getId(), updatedTitle.isEmpty() ? draft.getTitle() : updatedTitle, updatedContent);
                    draft.setTitle(updatedTitle.isEmpty() ? draft.getTitle() : updatedTitle);
                    draft.setContent(updatedContent);
                    titleView.setText(draft.getTitle());
                    markwon.setMarkdown(contentView, draft.getContent());
                    refreshVault();
                    Toast.makeText(requireContext(), "Changes saved", Toast.LENGTH_SHORT).show();
                }
                isEditing[0] = false;
                titleEdit.setVisibility(View.GONE);
                contentEdit.setVisibility(View.GONE);
                titleView.setVisibility(View.VISIBLE);
                contentView.setVisibility(View.VISIBLE);
                btnEdit.setText("Edit");
            }
        });

        sheetView.findViewById(R.id.btnSheetCopy).setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText(draft.getTitle(), draft.getContent()));
            Toast.makeText(requireContext(), "Copied to clipboard", Toast.LENGTH_SHORT).show();
        });

        sheetView.findViewById(R.id.btnSheetShare).setOnClickListener(v -> {
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_TEXT, draft.getContent());
            startActivity(Intent.createChooser(share, "Share via"));
        });

        sheetView.findViewById(R.id.btnSheetDelete).setOnClickListener(v -> {
            dialog.dismiss();
            int idx = draftList.indexOf(draft);
            onDeleteDraft(draft, Math.max(idx, 0));
        });

        sheetView.findViewById(R.id.btnSheetUseStudio).setOnClickListener(v -> {
            dialog.dismiss();
            requireContext().getSharedPreferences("studio_transfer", Context.MODE_PRIVATE)
                    .edit()
                    .putString("pending_product", draft.getTitle())
                    .putString("pending_highlights", draft.getContent().length() > 220
                            ? draft.getContent().substring(0, 220) : draft.getContent())
                    .apply();
            Toast.makeText(requireContext(), "Sent to AI Studio", Toast.LENGTH_SHORT).show();
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchToTab(R.id.nav_tools);
            }
        });

        dialog.show();
    }

    @Override
    public void onDeleteDraft(DraftModel draft, int position) {
        dbHelper.deleteDraft(draft.getId());
        if (position >= 0 && position < draftList.size()) {
            draftList.remove(position);
            adapter.notifyItemRemoved(position);
        }
        updateChipCounts();
        if (draftList.isEmpty()) {
            loadDraftsOnly();
        }

        Snackbar.make(recyclerSaved, "Item deleted", 5000)
                .setAction("Undo", v -> {
                    dbHelper.restoreDraft(draft);
                    refreshVault();
                })
                .show();
    }

    @Override
    public void onTogglePin(DraftModel draft) {
        boolean nextState = !draft.isPinned();
        dbHelper.setDraftPinned(draft.getId(), nextState);
        Toast.makeText(requireContext(), nextState ? "Pinned to top" : "Unpinned", Toast.LENGTH_SHORT).show();
        loadDraftsOnly();
    }

    @Override
    public void onSelectionChanged(int selectedCount) {
        if (selectedCount > 0) {
            layoutMultiSelectBar.setVisibility(View.VISIBLE);
            tvSelectedCount.setText(selectedCount + " selected");
        } else {
            layoutMultiSelectBar.setVisibility(View.GONE);
        }
    }
}