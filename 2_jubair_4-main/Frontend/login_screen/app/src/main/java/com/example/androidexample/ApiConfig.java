package com.example.androidexample;

/**
 * API Configuration class containing base URLs for HTTP and WebSocket connections
 */
public class ApiConfig {
    // Base URLs
    public static final String BASE_URL = "http://coms-3090-029.class.las.iastate.edu:8080";
    public static final String WS_BASE_URL = "ws://coms-3090-029.class.las.iastate.edu:8080";

    // Chat endpoints
    public static final String CHAT_CREATE_ROOM = BASE_URL + "/chat/create-room";
    public static final String CHAT_ALL_ROOMS = BASE_URL + "/chat/all";
    public static final String CHAT_USER = BASE_URL + "/chat/user/"; // + userEmail
    public static final String CHAT_ROOM = BASE_URL + "/chat/"; // + chatRoomId
    public static final String CHAT_ADD_USER = BASE_URL + "/chat/"; // + chatRoomId + "/add-user/" + userEmail
    public static final String CHAT_REMOVE_USER = BASE_URL + "/chat/"; // + chatRoomId + "/remove-user/" + userEmail
    public static final String CHAT_SEND_MESSAGE = BASE_URL + "/chat/"; // + chatRoomId + "/send-message"
    public static final String CHAT_GET_MESSAGES = BASE_URL + "/chat/"; // + chatRoomId + "/messages"
    public static final String CHAT_MESSAGE_READ = BASE_URL + "/chat/message/"; // + messageId + "/read"

    // RA On-Duty Chat endpoints (uses existing chat room structure)
    public static final String CHAT_RA_ON_DUTY = BASE_URL + "/chat/ra-on-duty";
    public static final String CHAT_RA_ON_DUTY_MESSAGES = BASE_URL + "/chat/ra-on-duty/messages";

    // WebSocket endpoint
    public static final String WS_CHAT = WS_BASE_URL + "/chat/"; // + chatRoomId + "/" + userEmail

    // Helper methods
    /**
     * Gets the URL for fetching all chat rooms.
     *
     * @return the URL for all chat rooms endpoint
     */
    public static String getAllRoomsUrl() {
        return CHAT_ALL_ROOMS;
    }

    /**
     * Gets the URL for fetching chat rooms for a specific user.
     *
     * @param userEmail the user's email
     * @return the URL for user-specific chat rooms
     */
    public static String getUserRoomsUrl(String userEmail) {
        return CHAT_USER + userEmail;
    }

    /**
     * Gets the URL for a specific chat room.
     *
     * @param chatRoomId the chat room ID
     * @return the URL for the chat room
     */
    public static String getChatRoomUrl(String chatRoomId) {
        return CHAT_ROOM + chatRoomId;
    }

    /**
     * Gets the URL for deleting a chat room.
     *
     * @param chatRoomId the chat room ID
     * @return the URL for deleting the chat room
     */
    public static String getDeleteChatRoomUrl(String chatRoomId) {
        return CHAT_ROOM + chatRoomId;
    }

    /**
     * Gets the URL for adding a user to a chat room.
     *
     * @param chatRoomId the chat room ID
     * @param userEmail the user's email
     * @return the URL for adding the user to the chat room
     */
    public static String getAddUserUrl(String chatRoomId, String userEmail) {
        return CHAT_ADD_USER + chatRoomId + "/add-user/" + userEmail;
    }

    /**
     * Gets the URL for removing a user from a chat room.
     *
     * @param chatRoomId the chat room ID
     * @param userEmail the user's email
     * @return the URL for removing the user from the chat room
     */
    public static String getRemoveUserUrl(String chatRoomId, String userEmail) {
        return CHAT_REMOVE_USER + chatRoomId + "/remove-user/" + userEmail;
    }

    /**
     * Gets the URL for sending a message to a chat room.
     *
     * @param chatRoomId the chat room ID
     * @return the URL for sending messages
     */
    public static String getSendMessageUrl(String chatRoomId) {
        return CHAT_SEND_MESSAGE + chatRoomId + "/send-message";
    }

    public static String getMessagesUrl(String chatRoomId) {
        return CHAT_GET_MESSAGES + chatRoomId + "/messages";
    }

    public static String getMarkMessageAsReadUrl(String messageId) {
        return CHAT_MESSAGE_READ + messageId + "/read";
    }

    public static String getWebSocketUrl(String chatRoomId, String userEmail) {
        return WS_CHAT + chatRoomId + "/" + userEmail;
    }

    // RA On-Duty Chat helper methods
    /**
     * Gets the URL for the RA On-Duty chat room (GET or create if not exists).
     *
     * @return the URL for RA On-Duty chat room
     */
    public static String getRaOnDutyChatUrl() {
        return CHAT_RA_ON_DUTY;
    }

    /**
     * Gets the URL for RA On-Duty chat messages.
     *
     * @return the URL for RA On-Duty chat messages
     */
    public static String getRaOnDutyChatMessagesUrl() {
        return CHAT_RA_ON_DUTY_MESSAGES;
    }

    // Lost and Found endpoints
    public static final String LOST_AND_FOUND_CREATE = BASE_URL + "/lostandfound/create";
    public static final String LOST_AND_FOUND_ALL = BASE_URL + "/lostandfound/all";
    public static final String LOST_AND_FOUND_BY_ID = BASE_URL + "/lostandfound/"; // + id
    public static final String LOST_AND_FOUND_BY_USER = BASE_URL + "/lostandfound/user/"; // + email
    public static final String LOST_AND_FOUND_BY_STATUS = BASE_URL + "/lostandfound/status/"; // + status (LOST/FOUND)
    public static final String LOST_AND_FOUND_UNRESOLVED_ALL = BASE_URL + "/lostandfound/unresolved/all";
    public static final String LOST_AND_FOUND_UNRESOLVED_BY_STATUS = BASE_URL + "/lostandfound/unresolved/"; // + status
    public static final String LOST_AND_FOUND_UPDATE = BASE_URL + "/lostandfound/"; // + id
    public static final String LOST_AND_FOUND_RESOLVE = BASE_URL + "/lostandfound/"; // + id + "/resolve"
    public static final String LOST_AND_FOUND_DELETE = BASE_URL + "/lostandfound/"; // + id

    // Lost and Found helper methods
    public static String getLostAndFoundByIdUrl(long id) {
        return LOST_AND_FOUND_BY_ID + id;
    }

    public static String getLostAndFoundByUserUrl(String email) {
        return LOST_AND_FOUND_BY_USER + email;
    }

    public static String getLostAndFoundByStatusUrl(String status) {
        return LOST_AND_FOUND_BY_STATUS + status;
    }

    public static String getLostAndFoundUnresolvedByStatusUrl(String status) {
        return LOST_AND_FOUND_UNRESOLVED_BY_STATUS + status;
    }

    public static String getLostAndFoundUpdateUrl(long id) {
        return LOST_AND_FOUND_UPDATE + id;
    }

    public static String getLostAndFoundResolveUrl(long id) {
        return LOST_AND_FOUND_RESOLVE + id + "/resolve";
    }

    public static String getLostAndFoundDeleteUrl(long id) {
        return LOST_AND_FOUND_DELETE + id;
    }

    // Issue Report endpoints
    public static final String ISSUE_REPORTS_BASE = BASE_URL + "/api/issue-reports";
    public static final String ISSUE_REPORTS_ACTIVE = ISSUE_REPORTS_BASE + "/active";
    public static final String ISSUE_REPORTS_URGENT = ISSUE_REPORTS_BASE + "/urgent";
    public static final String ISSUE_REPORTS_ASSIGNED_TO_ME = ISSUE_REPORTS_BASE + "/assigned-to/me";
    public static final String ISSUE_REPORTS_REPORTED_BY_ME = ISSUE_REPORTS_BASE + "/reported-by/me";
    public static final String ISSUE_REPORTS_DATE_RANGE = ISSUE_REPORTS_BASE + "/date-range";

    // Issue Report helper methods
    /**
     * Gets the base URL for all issue reports.
     * @return the base URL for issue reports
     */
    public static String getIssueReportsUrl() {
        return ISSUE_REPORTS_BASE;
    }

    /**
     * Gets the URL for a specific issue report by ID.
     * @param id the issue report ID
     * @return the URL for the specific issue report
     */
    public static String getIssueReportByIdUrl(long id) {
        return ISSUE_REPORTS_BASE + "/" + id;
    }

    /**
     * Gets the URL for active issues (OPEN + IN_PROGRESS).
     * @return the URL for active issues
     */
    public static String getActiveIssueReportsUrl() {
        return ISSUE_REPORTS_ACTIVE;
    }

    /**
     * Gets the URL for urgent issues.
     * @return the URL for urgent issues
     */
    public static String getUrgentIssueReportsUrl() {
        return ISSUE_REPORTS_URGENT;
    }

    /**
     * Gets the URL for issues assigned to current user.
     * @return the URL for issues assigned to me
     */
    public static String getIssueReportsAssignedToMeUrl() {
        return ISSUE_REPORTS_ASSIGNED_TO_ME;
    }

    /**
     * Gets the URL for issues reported by current user.
     * @return the URL for issues reported by me
     */
    public static String getIssueReportsReportedByMeUrl() {
        return ISSUE_REPORTS_REPORTED_BY_ME;
    }

    /**
     * Gets the URL for issues for a specific apartment.
     * @param apartmentId the apartment ID
     * @return the URL for apartment-specific issues
     */
    public static String getIssueReportsByApartmentUrl(long apartmentId) {
        return ISSUE_REPORTS_BASE + "/apartment/" + apartmentId;
    }

    /**
     * Gets the URL for unresolved issues for a specific apartment.
     * @param apartmentId the apartment ID
     * @return the URL for unresolved apartment-specific issues
     */
    public static String getUnresolvedIssueReportsByApartmentUrl(long apartmentId) {
        return ISSUE_REPORTS_BASE + "/apartment/" + apartmentId + "/unresolved";
    }

    /**
     * Gets the URL for issues within a date range.
     * @param start start datetime (e.g., "2025-01-01T10:00:00")
     * @param end end datetime (e.g., "2025-01-01T18:00:00")
     * @return the URL for date range query
     */
    public static String getIssueReportsByDateRangeUrl(String start, String end) {
        return ISSUE_REPORTS_DATE_RANGE + "?start=" + start + "&end=" + end;
    }

    /**
     * Gets the URL for assigning an issue to a user (MANAGER ONLY).
     * @param issueId the issue report ID
     * @param userId the user ID to assign to
     * @return the URL for assigning the issue
     */
    public static String getAssignIssueReportUrl(long issueId, long userId) {
        return ISSUE_REPORTS_BASE + "/" + issueId + "/assign/" + userId;
    }

    /**
     * Gets the URL for resolving an issue.
     * @param issueId the issue report ID
     * @return the URL for resolving the issue
     */
    public static String getResolveIssueReportUrl(long issueId) {
        return ISSUE_REPORTS_BASE + "/" + issueId + "/resolve";
    }

    /**
     * Gets the URL for closing an issue.
     * @param issueId the issue report ID
     * @return the URL for closing the issue
     */
    public static String getCloseIssueReportUrl(long issueId) {
        return ISSUE_REPORTS_BASE + "/" + issueId + "/close";
    }

    /**
     * Gets the URL for updating an issue report.
     * @param issueId the issue report ID
     * @return the URL for updating the issue
     */
    public static String getUpdateIssueReportUrl(long issueId) {
        return ISSUE_REPORTS_BASE + "/" + issueId;
    }

    /**
     * Gets the URL for deleting an issue report (MANAGER ONLY).
     * @param issueId the issue report ID
     * @return the URL for deleting the issue
     */
    public static String getDeleteIssueReportUrl(long issueId) {
        return ISSUE_REPORTS_BASE + "/" + issueId;
    }

    // Community Board endpoints
    public static final String COMMUNITY_BOARD_BASE = BASE_URL + "/community-board";
    public static final String COMMUNITY_BOARD_BY_ID = BASE_URL + "/community-board/"; // + id
    public static final String COMMUNITY_BOARD_BY_USER = BASE_URL + "/community-board/user/"; // + email

    // Community Board helper methods
    /**
     * Gets the URL for all community board posts with optional filters.
     * Use COMMUNITY_BOARD_BASE and append query params for filtering.
     *
     * @return the base URL for community board posts
     */
    public static String getCommunityBoardUrl() {
        return COMMUNITY_BOARD_BASE;
    }

    /**
     * Gets the URL for a specific community board post by ID.
     *
     * @param id the post ID
     * @return the URL for the post
     */
    public static String getCommunityBoardByIdUrl(long id) {
        return COMMUNITY_BOARD_BY_ID + id;
    }

    /**
     * Gets the URL for community board posts by a specific user.
     *
     * @param email the user's email
     * @return the URL for user-specific posts
     */
    public static String getCommunityBoardByUserUrl(String email) {
        return COMMUNITY_BOARD_BY_USER + email;
    }

    /**
     * Gets the URL for updating a community board post status.
     *
     * @param id the post ID
     * @return the URL for updating post status
     */
    public static String getCommunityBoardUpdateStatusUrl(long id) {
        return COMMUNITY_BOARD_BY_ID + id + "/status";
    }

    /**
     * Gets the URL for deleting a community board post.
     *
     * @param id the post ID
     * @param userEmail the user's email (for authorization)
     * @return the URL for deleting the post
     */
    public static String getCommunityBoardDeleteUrl(long id, String userEmail) {
        return COMMUNITY_BOARD_BY_ID + id + "?userEmail=" + userEmail;
    }

    /**
     * Gets the URL for retrieving comments on a specific community board post.
     *
     * @param postId the post ID
     * @return the URL for getting comments
     */
    public static String getCommunityBoardCommentsUrl(long postId) {
        return COMMUNITY_BOARD_BY_ID + postId + "/comments";
    }

    /**
     * Gets the URL for creating a comment on a community board post.
     *
     * @param postId the post ID
     * @return the URL for creating a comment
     */
    public static String getCommunityBoardCreateCommentUrl(long postId) {
        return COMMUNITY_BOARD_BY_ID + postId + "/comments";
    }

    /**
     * Gets the URL for updating a community board comment.
     *
     * @param commentId the comment ID
     * @return the URL for updating a comment
     */
    public static String getCommunityBoardUpdateCommentUrl(long commentId) {
        return COMMUNITY_BOARD_BASE + "/comments/" + commentId;
    }

    /**
     * Gets the URL for deleting a community board comment.
     *
     * @param commentId the comment ID
     * @param userEmail the user's email (for authorization)
     * @return the URL for deleting a comment
     */
    public static String getCommunityBoardDeleteCommentUrl(long commentId, String userEmail) {
        return COMMUNITY_BOARD_BASE + "/comments/" + commentId + "?userEmail=" + userEmail;
    }

    /**
     * Gets the URL for adding a reaction to a comment.
     *
     * @param commentId the comment ID
     * @return the URL for adding a reaction
     */
    public static String getAddCommentReactionUrl(long commentId) {
        return COMMUNITY_BOARD_BASE + "/comments/" + commentId + "/reactions";
    }

    /**
     * Gets the URL for removing a reaction from a comment.
     *
     * @param commentId the comment ID
     * @param userEmail the user's email
     * @param reactionType the type of reaction to remove
     * @return the URL for removing a reaction
     */
    public static String getRemoveCommentReactionUrl(long commentId, String userEmail, String reactionType) {
        return COMMUNITY_BOARD_BASE + "/comments/" + commentId + "/reactions?userEmail=" + userEmail + "&reactionType=" + reactionType;
    }

    /**
     * Gets the URL for retrieving reactions for a comment.
     *
     * @param commentId the comment ID
     * @return the URL for getting reactions
     */
    public static String getCommentReactionsUrl(long commentId) {
        return COMMUNITY_BOARD_BASE + "/comments/" + commentId + "/reactions";
    }
}

