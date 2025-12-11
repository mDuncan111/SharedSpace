package com.example.androidexample;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for displaying chat messages in a RecyclerView.
 * Provides different styling for sent and received messages with read receipts.
 */
public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.MessageViewHolder> {

    private List<Message> messages;

    /**
     * Constructs a MessageAdapter with an empty message list.
     */
    public MessageAdapter() {
        this.messages = new ArrayList<>();
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_message, parent, false);
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        Message message = messages.get(position);

        holder.tvMessageContent.setText(message.getContent());
        holder.tvSenderName.setText(message.getSenderName());
        holder.tvMessageTime.setText(message.getTimestamp());

        // Get the layout params to set gravity
        android.widget.FrameLayout.LayoutParams params =
            (android.widget.FrameLayout.LayoutParams) holder.messageContainer.getLayoutParams();

        // Style message bubble based on sender
        if (message.isSentByMe()) {
            // My messages - align right with blue background
            params.gravity = Gravity.END;
            holder.messageContainer.setLayoutParams(params);
            holder.messageBubble.setCardBackgroundColor(0xFF2196F3); // Blue
            holder.tvSenderName.setVisibility(View.GONE);

            // Show read receipt for sent messages
            if (message.isRead()) {
                // Double checkmark for read messages
                holder.ivReadReceipt.setImageResource(R.drawable.ic_checkmark_double);
                holder.ivReadReceipt.setVisibility(View.VISIBLE);
            } else if (message.isDelivered()) {
                // Single checkmark for delivered messages
                holder.ivReadReceipt.setImageResource(R.drawable.ic_checkmark_single);
                holder.ivReadReceipt.setVisibility(View.VISIBLE);
            } else {
                // No checkmark for undelivered messages
                holder.ivReadReceipt.setVisibility(View.GONE);
            }
        } else {
            // Other's messages - align left with gray background
            params.gravity = Gravity.START;
            holder.messageContainer.setLayoutParams(params);
            holder.messageBubble.setCardBackgroundColor(0xFF424242); // Dark gray
            holder.tvSenderName.setVisibility(View.VISIBLE);
            // Don't show read receipts for received messages
            holder.ivReadReceipt.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    /**
     * Replaces all messages in the adapter with a new list.
     *
     * @param messages the new list of messages to display
     */
    public void setMessages(List<Message> messages) {
        this.messages = messages;
        notifyDataSetChanged();
    }

    /**
     * Adds a single message to the end of the list.
     *
     * @param message the message to add
     */
    public void addMessage(Message message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {
        LinearLayout messageContainer;
        CardView messageBubble;
        TextView tvMessageContent, tvSenderName, tvMessageTime;
        ImageView ivReadReceipt;

        public MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            messageContainer = itemView.findViewById(R.id.messageContainer);
            messageBubble = itemView.findViewById(R.id.messageBubble);
            tvMessageContent = itemView.findViewById(R.id.tvMessageContent);
            tvSenderName = itemView.findViewById(R.id.tvSenderName);
            tvMessageTime = itemView.findViewById(R.id.tvMessageTime);
            ivReadReceipt = itemView.findViewById(R.id.ivReadReceipt);
        }
    }
}

