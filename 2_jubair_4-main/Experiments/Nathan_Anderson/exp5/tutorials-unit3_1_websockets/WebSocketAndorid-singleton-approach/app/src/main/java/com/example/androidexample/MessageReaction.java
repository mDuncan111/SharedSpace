package com.example.androidexample;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Model class representing reactions to a chat message.
 * Stores reaction emojis and the users who have reacted with each.
 */
public class MessageReaction {

    private final Map<String, List<String>> reactionMap; // emoji -> list of usernames

    public MessageReaction() {
        this.reactionMap = new HashMap<>();
    }

    /**
     * Adds a reaction from a user to this message.
     *
     * @param emoji    The reaction emoji (e.g., "👍", "❤️", "😂")
     * @param username The username of the user adding the reaction
     */
    public void addReaction(String emoji, String username) {
        if (!reactionMap.containsKey(emoji)) {
            reactionMap.put(emoji, new ArrayList<>());
        }
        List<String> users = reactionMap.get(emoji);
        if (users != null && !users.contains(username)) {
            users.add(username);
        }
    }

    /**
     * Removes a reaction from a user for this message.
     *
     * @param emoji    The reaction emoji
     * @param username The username of the user removing the reaction
     */
    public void removeReaction(String emoji, String username) {
        if (reactionMap.containsKey(emoji)) {
            List<String> users = reactionMap.get(emoji);
            if (users != null) {
                users.remove(username);
                if (users.isEmpty()) {
                    reactionMap.remove(emoji);
                }
            }
        }
    }

    /**
     * Gets the count of a specific reaction.
     *
     * @param emoji The reaction emoji
     * @return The count of users who have reacted with this emoji
     */
    public int getReactionCount(String emoji) {
        if (reactionMap.containsKey(emoji)) {
            List<String> users = reactionMap.get(emoji);
            return users != null ? users.size() : 0;
        }
        return 0;
    }

    /**
     * Gets all reactions on this message.
     *
     * @return Map of emoji -> list of usernames
     */
    public Map<String, List<String>> getAllReactions() {
        return reactionMap;
    }

    /**
     * Checks if a user has already reacted with a specific emoji.
     *
     * @param emoji    The reaction emoji
     * @param username The username to check
     * @return True if the user has reacted with this emoji, false otherwise
     */
    public boolean hasUserReacted(String emoji, String username) {
        if (reactionMap.containsKey(emoji)) {
            List<String> users = reactionMap.get(emoji);
            return users != null && users.contains(username);
        }
        return false;
    }

    /**
     * Gets a list of all unique emoji reactions on this message.
     *
     * @return List of emoji strings
     */
    public List<String> getUniqueReactions() {
        return new ArrayList<>(reactionMap.keySet());
    }

    /**
     * Clears all reactions from this message.
     */
    public void clearReactions() {
        reactionMap.clear();
    }
}
