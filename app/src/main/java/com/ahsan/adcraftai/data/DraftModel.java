package com.ahsan.adcraftai.data;

public class DraftModel {
    private final int id;
    private String title;
    private final String category;
    private String content;
    private final String createdDate;
    private final long createdAt;
    private boolean isPinned;

    public DraftModel(int id, String title, String category, String content, String createdDate, long createdAt, boolean isPinned) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.content = content;
        this.createdDate = createdDate;
        this.createdAt = createdAt;
        this.isPinned = isPinned;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCategory() { return category; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getCreatedDate() { return createdDate; }
    public long getCreatedAt() { return createdAt; }
    public boolean isPinned() { return isPinned; }
    public void setPinned(boolean pinned) { isPinned = pinned; }
}