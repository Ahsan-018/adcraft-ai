package com.ahsan.adcraftai.adapters;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ahsan.adcraftai.R;
import com.ahsan.adcraftai.data.ChatMessage;
import com.google.android.material.button.MaterialButton;

import java.util.List;

import io.noties.markwon.Markwon;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ChatViewHolder> {

    public interface ChatActionListener {
        void onSaveToVault(String content);
        void onRegenerate(int botMessagePosition);
        void onUseInStudio(String content);
        void onRetryLast();
    }

    private final List<ChatMessage> messageList;
    private final Markwon markwon;
    private final ChatActionListener actionListener;

    public ChatAdapter(Context context, List<ChatMessage> messageList, ChatActionListener listener) {
        this.messageList = messageList;
        this.markwon = Markwon.create(context);
        this.actionListener = listener;
    }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_message, parent, false);
        return new ChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        ChatMessage msg = messageList.get(position);

        // Subtle slide/fade entry animation
        holder.itemView.setAlpha(0f);
        holder.itemView.setTranslationY(14f);
        holder.itemView.animate().alpha(1f).translationY(0f).setDuration(220).start();

        if (msg.isUser()) {
            holder.layoutUser.setVisibility(View.VISIBLE);
            holder.layoutBotRow.setVisibility(View.GONE);
            holder.tvUser.setText(msg.getText());
            holder.tvUserTime.setText(msg.getTimestamp());
        } else {
            holder.layoutUser.setVisibility(View.GONE);
            holder.layoutBotRow.setVisibility(View.VISIBLE);
            holder.tvBotTime.setText(msg.getTimestamp());

            if (msg.isTyping()) {
                holder.layoutTypingDots.setVisibility(View.VISIBLE);
                holder.tvBot.setVisibility(View.GONE);
                holder.layoutBotActions.setVisibility(View.GONE);
                holder.btnRetryChat.setVisibility(View.GONE);
                animateDot(holder.dot1, 0);
                animateDot(holder.dot2, 180);
                animateDot(holder.dot3, 360);
            } else {
                holder.layoutTypingDots.setVisibility(View.GONE);
                holder.tvBot.setVisibility(View.VISIBLE);
                markwon.setMarkdown(holder.tvBot, msg.getText());

                if (msg.isError()) {
                    holder.layoutBotActions.setVisibility(View.GONE);
                    holder.btnRetryChat.setVisibility(View.VISIBLE);
                    holder.btnRetryChat.setOnClickListener(v -> actionListener.onRetryLast());
                } else {
                    holder.btnRetryChat.setVisibility(View.GONE);
                    holder.layoutBotActions.setVisibility(msg.isGreeting() ? View.GONE : View.VISIBLE);

                    holder.btnChatCopy.setOnClickListener(v -> {
                        ClipboardManager cm = (ClipboardManager) v.getContext().getSystemService(Context.CLIPBOARD_SERVICE);
                        cm.setPrimaryClip(ClipData.newPlainText("FEM Strategy", msg.getText()));
                        Toast.makeText(v.getContext(), "Copied to clipboard", Toast.LENGTH_SHORT).show();
                    });

                    holder.btnChatSave.setOnClickListener(v -> {
                        actionListener.onSaveToVault(msg.getText());
                        holder.btnChatSave.setText("Saved");
                    });

                    holder.btnChatRegenerate.setOnClickListener(v -> {
                        int pos = holder.getAdapterPosition();
                        if (pos != RecyclerView.NO_POSITION) {
                            actionListener.onRegenerate(pos);
                        }
                    });

                    holder.btnChatUseStudio.setOnClickListener(v -> actionListener.onUseInStudio(msg.getText()));
                }
            }
        }
    }

    private void animateDot(View dot, long delay) {
        ObjectAnimator anim = ObjectAnimator.ofFloat(dot, "alpha", 0.25f, 1.0f);
        anim.setDuration(500);
        anim.setStartDelay(delay);
        anim.setRepeatMode(ValueAnimator.REVERSE);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.start();
    }

    @Override
    public int getItemCount() {
        return messageList.size();
    }

    static class ChatViewHolder extends RecyclerView.ViewHolder {
        LinearLayout layoutUser, layoutBotRow, layoutTypingDots, layoutBotActions;
        TextView tvUser, tvUserTime, tvBot, tvBotTime;
        TextView btnChatCopy, btnChatSave, btnChatRegenerate, btnChatUseStudio;
        MaterialButton btnRetryChat;
        View dot1, dot2, dot3;

        ChatViewHolder(@NonNull View itemView) {
            super(itemView);
            layoutUser = itemView.findViewById(R.id.layoutUserBubble);
            layoutBotRow = itemView.findViewById(R.id.layoutBotRow);
            layoutTypingDots = itemView.findViewById(R.id.layoutTypingDots);
            layoutBotActions = itemView.findViewById(R.id.layoutBotActions);

            tvUser = itemView.findViewById(R.id.tvUserMessage);
            tvUserTime = itemView.findViewById(R.id.tvUserTime);
            tvBot = itemView.findViewById(R.id.tvBotMessage);
            tvBotTime = itemView.findViewById(R.id.tvBotTime);

            btnChatCopy = itemView.findViewById(R.id.btnChatCopy);
            btnChatSave = itemView.findViewById(R.id.btnChatSave);
            btnChatRegenerate = itemView.findViewById(R.id.btnChatRegenerate);
            btnChatUseStudio = itemView.findViewById(R.id.btnChatUseStudio);
            btnRetryChat = itemView.findViewById(R.id.btnRetryChat);

            dot1 = itemView.findViewById(R.id.dot1);
            dot2 = itemView.findViewById(R.id.dot2);
            dot3 = itemView.findViewById(R.id.dot3);
        }
    }
}