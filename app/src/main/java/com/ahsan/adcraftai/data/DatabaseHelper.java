package com.ahsan.adcraftai.data;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "adcraft_vault.db";
    private static final int DATABASE_VERSION = 3;

    private static final String PREF_VAULT = "vault_badge_prefs";
    private static final String KEY_UNSEEN_COUNT = "unseen_saved_count";

    // Table 1: Saved Vault Drafts
    private static final String TABLE_DRAFTS = "drafts";
    private static final String COL_ID = "id";
    private static final String COL_TITLE = "title";
    private static final String COL_CATEGORY = "category";
    private static final String COL_CONTENT = "content";
    private static final String COL_DATE = "created_date";
    private static final String COL_CREATED_AT = "created_at";
    private static final String COL_IS_PINNED = "is_pinned";

    // Table 2: Strategy Chat History
    private static final String TABLE_CHAT = "chat_history";
    private static final String COL_CHAT_ID = "id";
    private static final String COL_CHAT_MSG = "message";
    private static final String COL_CHAT_IS_USER = "is_user";
    private static final String COL_CHAT_TIME = "timestamp";

    private final Context appContext;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createDraftsTable = "CREATE TABLE IF NOT EXISTS " + TABLE_DRAFTS + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_TITLE + " TEXT, " +
                COL_CATEGORY + " TEXT, " +
                COL_CONTENT + " TEXT, " +
                COL_DATE + " TEXT, " +
                COL_CREATED_AT + " INTEGER DEFAULT 0, " +
                COL_IS_PINNED + " INTEGER DEFAULT 0)";
        db.execSQL(createDraftsTable);

        String createChatTable = "CREATE TABLE IF NOT EXISTS " + TABLE_CHAT + " (" +
                COL_CHAT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_CHAT_MSG + " TEXT, " +
                COL_CHAT_IS_USER + " INTEGER, " +
                COL_CHAT_TIME + " TEXT)";
        db.execSQL(createChatTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        onCreate(db);
        try {
            db.execSQL("ALTER TABLE " + TABLE_DRAFTS + " ADD COLUMN " + COL_CREATED_AT + " INTEGER DEFAULT 0");
        } catch (Exception ignored) {}
        try {
            db.execSQL("ALTER TABLE " + TABLE_DRAFTS + " ADD COLUMN " + COL_IS_PINNED + " INTEGER DEFAULT 0");
        } catch (Exception ignored) {}
    }

    // ==================== UNSEEN BADGE COUNT (POINT 1) ====================

    public int getUnseenCount() {
        SharedPreferences prefs = appContext.getSharedPreferences(PREF_VAULT, Context.MODE_PRIVATE);
        return prefs.getInt(KEY_UNSEEN_COUNT, 0);
    }

    public void incrementUnseenCount() {
        SharedPreferences prefs = appContext.getSharedPreferences(PREF_VAULT, Context.MODE_PRIVATE);
        int current = prefs.getInt(KEY_UNSEEN_COUNT, 0);
        prefs.edit().putInt(KEY_UNSEEN_COUNT, current + 1).apply();
    }

    public void clearUnseenCount() {
        SharedPreferences prefs = appContext.getSharedPreferences(PREF_VAULT, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_UNSEEN_COUNT, 0).apply();
    }

    // ==================== SMART TITLE GENERATOR (POINT 7) ====================

    public static String generateSmartTitle(String rawTitle, String category, String content) {
        if (rawTitle != null && !rawTitle.trim().isEmpty()
                && !rawTitle.equalsIgnoreCase("Strategy Advice")
                && !rawTitle.equalsIgnoreCase("Untitled")) {
            return rawTitle.trim();
        }
        if (content != null && !content.trim().isEmpty()) {
            String[] lines = content.trim().split("\\n");
            for (String line : lines) {
                String clean = line.replaceAll("[#*`>\\-•]", "").trim();
                if (clean.length() >= 6) {
                    if (clean.length() > 42) {
                        clean = clean.substring(0, 42).trim() + "...";
                    }
                    return clean;
                }
            }
        }
        return (category != null && !category.isEmpty()) ? category : "Saved Item";
    }

    // ==================== SAVED VAULT METHODS ====================

    public long insertDraft(String title, String category, String content) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        String smartTitle = generateSmartTitle(title, category, content);
        values.put(COL_TITLE, smartTitle);
        values.put(COL_CATEGORY, category);
        values.put(COL_CONTENT, content);

        long now = System.currentTimeMillis();
        String currentDate = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date(now));
        values.put(COL_DATE, currentDate);
        values.put(COL_CREATED_AT, now);
        values.put(COL_IS_PINNED, 0);

        long id = db.insert(TABLE_DRAFTS, null, values);
        if (id != -1) {
            incrementUnseenCount();
        }
        return id;
    }

    public long restoreDraft(DraftModel draft) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_TITLE, draft.getTitle());
        values.put(COL_CATEGORY, draft.getCategory());
        values.put(COL_CONTENT, draft.getContent());
        values.put(COL_DATE, draft.getCreatedDate());
        values.put(COL_CREATED_AT, draft.getCreatedAt());
        values.put(COL_IS_PINNED, draft.isPinned() ? 1 : 0);
        return db.insert(TABLE_DRAFTS, null, values);
    }

    public void updateDraft(int id, String newTitle, String newContent) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_TITLE, newTitle.trim());
        values.put(COL_CONTENT, newContent.trim());
        db.update(TABLE_DRAFTS, values, COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public void setDraftPinned(int id, boolean pinned) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_IS_PINNED, pinned ? 1 : 0);
        db.update(TABLE_DRAFTS, values, COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public List<DraftModel> getAllDrafts(String categoryFilter, String searchQuery, boolean newestFirst) {
        List<DraftModel> draftList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String query = "SELECT * FROM " + TABLE_DRAFTS + " WHERE 1=1";
        List<String> args = new ArrayList<>();

        if (categoryFilter != null && !categoryFilter.equals("All")) {
            query += " AND " + COL_CATEGORY + " = ?";
            args.add(categoryFilter);
        }

        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            query += " AND (" + COL_TITLE + " LIKE ? OR " + COL_CONTENT + " LIKE ? OR " + COL_CATEGORY + " LIKE ?)";
            String likePattern = "%" + searchQuery.trim() + "%";
            args.add(likePattern);
            args.add(likePattern);
            args.add(likePattern);
        }

        // Pinned items always stay at top, then sorted by Newest or Oldest
        String dir = newestFirst ? "DESC" : "ASC";
        query += " ORDER BY " + COL_IS_PINNED + " DESC, " + COL_ID + " " + dir;

        Cursor cursor = db.rawQuery(query, args.toArray(new String[0]));
        if (cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ID));
                String title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE));
                String category = cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY));
                String content = cursor.getString(cursor.getColumnIndexOrThrow(COL_CONTENT));
                String date = cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE));
                long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_CREATED_AT));
                boolean isPinned = cursor.getInt(cursor.getColumnIndexOrThrow(COL_IS_PINNED)) == 1;

                String displayTitle = generateSmartTitle(title, category, content);
                draftList.add(new DraftModel(id, displayTitle, category, content, date, createdAt, isPinned));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return draftList;
    }

    public Map<String, Integer> getCategoryCounts() {
        Map<String, Integer> counts = new HashMap<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT " + COL_CATEGORY + ", COUNT(*) FROM " + TABLE_DRAFTS + " GROUP BY " + COL_CATEGORY, null);
        int total = 0;
        if (c.moveToFirst()) {
            do {
                String cat = c.getString(0);
                int count = c.getInt(1);
                counts.put(cat, count);
                total += count;
            } while (c.moveToNext());
        }
        c.close();
        counts.put("All", total);
        return counts;
    }

    public void deleteDraft(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_DRAFTS, COL_ID + " = ?", new String[]{String.valueOf(id)});
    }
    public void deleteAllDrafts() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.execSQL("DELETE FROM " + TABLE_DRAFTS);
        clearUnseenCount();
    }

    // ==================== CHAT HISTORY METHODS ====================

    public void saveChatMessage(ChatMessage msg) {
        if (msg.isGreeting() || msg.isError() || msg.isTyping()) return;
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_CHAT_MSG, msg.getText());
        values.put(COL_CHAT_IS_USER, msg.isUser() ? 1 : 0);
        values.put(COL_CHAT_TIME, msg.getTimestamp());
        db.insert(TABLE_CHAT, null, values);
    }

    public List<ChatMessage> getAllChatMessages() {
        List<ChatMessage> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        onCreate(db);
        Cursor cursor = db.rawQuery("SELECT " + COL_CHAT_MSG + ", " + COL_CHAT_IS_USER + ", " + COL_CHAT_TIME +
                " FROM " + TABLE_CHAT + " ORDER BY " + COL_CHAT_ID + " ASC", null);
        if (cursor.moveToFirst()) {
            do {
                String text = cursor.getString(0);
                boolean isUser = cursor.getInt(1) == 1;
                String time = cursor.getString(2);
                list.add(new ChatMessage(text, isUser, time, false, false, false));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public void clearChatHistory() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.execSQL("DELETE FROM " + TABLE_CHAT);
    }
}