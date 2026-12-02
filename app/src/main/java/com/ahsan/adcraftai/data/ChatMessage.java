package com.ahsan.adcraftai.data;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ChatMessage {
    private String text;
    private final boolean isUser;
    private final String timestamp;
    private boolean isGreeting;
    private boolean isError;
    private boolean isTyping;

    public ChatMessage(String text, boolean isUser) {
        this.text = text;
        this.isUser = isUser;
        this.timestamp = new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date());
    }

    public ChatMessage(String text, boolean isUser, String timestamp, boolean isGreeting, boolean isError, boolean isTyping) {
        this.text = text;
        this.isUser = isUser;
        this.timestamp = timestamp;
        this.isGreeting = isGreeting;
        this.isError = isError;
        this.isTyping = isTyping;
    }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public boolean isUser() { return isUser; }
    public String getTimestamp() { return timestamp; }
    public boolean isGreeting() { return isGreeting; }
    public boolean isError() { return isError; }
    public boolean isTyping() { return isTyping; }
}