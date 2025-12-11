package com.example.androidexample;

import android.app.Dialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.Button;
import android.view.View;
import java.util.List;
import java.util.Map;

/**
 * RecyclerView adapter for displaying chat messages in message bubbles.
 */
public class ChatMessageAdapter extends RecyclerView.Adapter<ChatMessageAdapter.MessageViewHolder> {

    private final List<ChatMessage> messages;
    private OnReactionClickListener reactionListener;
    private String currentUsername;
    private Context context;

    public interface OnReactionClickListener {
        void onAddReactionClick(int messagePosition);
        void onReactionClick(int messagePosition, String emoji);
    }

    public ChatMessageAdapter(List<ChatMessage> messages) {
        this.messages = messages;
        this.currentUsername = "You";
    }

    public void setContext(Context context) {
        this.context = context;
    }

    public void setCurrentUsername(String username) {
        this.currentUsername = username;
    }

    public void setOnReactionClickListener(OnReactionClickListener listener) {
        this.reactionListener = listener;
    }

    @Override
    public int getItemViewType(int position) {
        return messages.get(position).getMessageType();
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (context == null) {
            context = parent.getContext();
        }
        int layoutId = (viewType == ChatMessage.TYPE_SENT)
            ? R.layout.message_item_sent
            : R.layout.message_item_received;

        return new MessageViewHolder(
            LayoutInflater.from(parent.getContext()).inflate(layoutId, parent, false)
        );
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        ChatMessage message = messages.get(position);
        holder.senderNameTextView.setText(message.getSenderName());
        holder.messageTextView.setText(message.getMessageText());

        // Hide reactions container (we'll show them in a bubble instead)
        holder.reactionsContainer.setVisibility(View.GONE);

        // Setup upvote/downvote buttons with toggle functionality
        if (reactionListener != null) {
            MessageReaction reactions = message.getReactions();

            // Check if current user has upvoted
            boolean hasUpvoted = reactions.hasUserReacted("👍", currentUsername);
            updateButtonState(holder.addReactionBtnUp, hasUpvoted);

            // Check if current user has downvoted
            boolean hasDownvoted = reactions.hasUserReacted("👎", currentUsername);
            updateButtonState(holder.addReactionBtnDown, hasDownvoted);

            // Upvote button listener - show bubble on long click, toggle on short click
            holder.addReactionBtnUp.setOnClickListener(v -> {
                if (reactionListener != null) {
                    reactionListener.onReactionClick(position, "👍");
                }
            });

            holder.addReactionBtnUp.setOnLongClickListener(v -> {
                showReactionBubble(message, position);
                return true;
            });

            // Downvote button listener - show bubble on long click, toggle on short click
            holder.addReactionBtnDown.setOnClickListener(v -> {
                if (reactionListener != null) {
                    reactionListener.onReactionClick(position, "👎");
                }
            });

            holder.addReactionBtnDown.setOnLongClickListener(v -> {
                showReactionBubble(message, position);
                return true;
            });
        }
    }

    /**
     * Shows a centered bubble dialog with all reactions for a message.
     */
    private void showReactionBubble(ChatMessage message, int position) {
        if (context == null) return;

        Dialog dialog = new Dialog(context, android.R.style.Theme_Translucent_NoTitleBar);
        View bubbleView = LayoutInflater.from(context).inflate(R.layout.reaction_bubble_dialog, null);
        dialog.setContentView(bubbleView);

        LinearLayout reactionsListContainer = bubbleView.findViewById(R.id.reactionsListContainer);
        TextView noReactionsText = bubbleView.findViewById(R.id.noReactionsText);
        Button closeBubbleBtn = bubbleView.findViewById(R.id.closeBubbleBtn);
        View overlay = bubbleView.findViewById(R.id.overlay);

        MessageReaction reactions = message.getReactions();
        Map<String, List<String>> reactionMap = reactions.getAllReactions();

        reactionsListContainer.removeAllViews();

        if (reactionMap.isEmpty()) {
            noReactionsText.setVisibility(View.VISIBLE);
        } else {
            noReactionsText.setVisibility(View.GONE);

            // Display each reaction with count and list of users
            for (String emoji : reactionMap.keySet()) {
                List<String> users = reactionMap.get(emoji);
                int count = users != null ? users.size() : 0;

                LinearLayout reactionItem = new LinearLayout(context);
                reactionItem.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ));
                reactionItem.setOrientation(LinearLayout.HORIZONTAL);
                reactionItem.setPadding(0, 8, 0, 8);

                // Emoji
                TextView emojiView = new TextView(context);
                emojiView.setText(emoji);
                emojiView.setTextSize(20);
                emojiView.setPadding(8, 0, 12, 0);
                reactionItem.addView(emojiView);

                // Count and users
                TextView detailsView = new TextView(context);
                StringBuilder userList = new StringBuilder(count + " ");
                userList.append(count == 1 ? "reaction" : "reactions");
                if (users != null && !users.isEmpty()) {
                    userList.append(": ").append(String.join(", ", users));
                }
                detailsView.setText(userList.toString());
                detailsView.setTextSize(13);
                detailsView.setTextColor(0xFFCCCCCC);
                reactionItem.addView(detailsView);

                reactionsListContainer.addView(reactionItem);
            }
        }

        closeBubbleBtn.setOnClickListener(v -> dialog.dismiss());
        overlay.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    /**
     * Updates button visual state based on whether user has reacted.
     */
    private void updateButtonState(Button button, boolean isActive) {
        if (isActive) {
            button.setAlpha(1.0f);
            button.setScaleX(1.2f);
            button.setScaleY(1.2f);
        } else {
            button.setAlpha(0.6f);
            button.setScaleX(1.0f);
            button.setScaleY(1.0f);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    /**
     * ViewHolder for message items.
     */
    public static class MessageViewHolder extends RecyclerView.ViewHolder {
        TextView senderNameTextView;
        TextView messageTextView;
        LinearLayout reactionsContainer;
        Button addReactionBtnUp;
        Button addReactionBtnDown;

        public MessageViewHolder(@NonNull android.view.View itemView) {
            super(itemView);
            senderNameTextView = itemView.findViewById(R.id.messageSenderName);
            messageTextView = itemView.findViewById(R.id.messageText);
            reactionsContainer = itemView.findViewById(R.id.reactionsContainer);
            addReactionBtnUp = itemView.findViewById(R.id.addReactionBtnUp);
            addReactionBtnDown = itemView.findViewById(R.id.addReactionBtnDown);
        }
    }

    /**
     * Adds a new message to the list and notifies the adapter.
     */
    public void addMessage(ChatMessage message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    /**
     * Updates a message's reactions and notifies the adapter.
     */
    public void updateMessageReactions(int position, MessageReaction reactions) {
        if (position >= 0 && position < messages.size()) {
            messages.get(position).setReactions(reactions);
            notifyItemChanged(position);
        }
    }
}
