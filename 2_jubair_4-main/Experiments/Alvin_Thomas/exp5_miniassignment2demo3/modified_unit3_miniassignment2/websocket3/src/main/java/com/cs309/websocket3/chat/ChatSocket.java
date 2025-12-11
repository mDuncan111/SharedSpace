package com.cs309.websocket3.chat;

import java.io.IOException;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;

import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;

@Controller      // this is needed for this to be an endpoint to springboot
@ServerEndpoint(value = "/chat/{username}")  // this is Websocket url
public class ChatSocket {

  // cannot autowire static directly (instead we do it by the below
  // method
	private static MessageRepository msgRepo;
	private static ReactionRepository reactionRepo;

	private static final Logger logger = LoggerFactory.getLogger(ChatSocket.class);

	private static Map<Session, String> sessionUsernameMap = new Hashtable<>();
	private static Map<String, Session> usernameSessionMap = new Hashtable<>();

	/*
   * Grabs the MessageRepository singleton from the Spring Application
   * Context.  This works because of the @Controller annotation on this
   * class and because the variable is declared as static.
   * There are other ways to set this. However, this approach is
   * easiest.
	 */
	@Autowired
	public void setMessageRepository(MessageRepository repo) {
		msgRepo = repo;  // we are setting the static variable
	}

	@Autowired
	public void setReactionRepository(ReactionRepository repo) {
		reactionRepo = repo;  // we are setting the static variable
	}


	@OnOpen
	public void onOpen(Session session, @PathParam("username") String username) 
      throws IOException {

		logger.info("Entered into Open");

    // store connecting user information
		sessionUsernameMap.put(session, username);
		usernameSessionMap.put(username, session);

		//Send chat history to the newly connected user
		sendMessageToPArticularUser(username, getChatHistory());
		
    // broadcast that new user joined
		String message = username + " has Joined the Chat";
		broadcast(message);

		// broadcast updated user list
		broadcastUserList();
	}


	@OnMessage
	public void onMessage(Session session, String message) throws IOException {

		// Handle new messages
		logger.info("Entered into Message: Got Message:" + message);
		String username = sessionUsernameMap.get(session);

		if (message.startsWith("REACT:")) {
			// Format: REACT:messageId:reactionType
			String[] parts = message.split(":");
			if (parts.length == 3) {
				Long messageId = Long.parseLong(parts[1]);
				String reactionType = parts[2];
				Reaction reaction = new Reaction(messageId, username, reactionType);
				reactionRepo.save(reaction);
				// Broadcast the reaction
				String reactionJson = "{\"type\":\"reaction\", \"messageId\":" + messageId + ", \"username\":\"" + username + "\", \"reactionType\":\"" + reactionType + "\"}";
				broadcast(reactionJson);
			}
		} else if (message.startsWith("@")) {
			String destUsername = message.split(" ")[0].substring(1);
			String actualMessage = message.substring(message.indexOf(" ") + 1);

			Message msg = new Message(username, actualMessage);
			msgRepo.save(msg);

			String msgJson = "{\"type\":\"message\", \"id\":" + msg.getId() + ", \"username\":\"" + username + "\", \"content\":\"" + actualMessage + "\", \"dm\":true}";
			sendMessageToPArticularUser(destUsername, msgJson);
			sendMessageToPArticularUser(username, msgJson);

		} else {
			Message msg = new Message(username, message);
			msgRepo.save(msg);
			String msgJson = "{\"type\":\"message\", \"id\":" + msg.getId() + ", \"username\":\"" + username + "\", \"content\":\"" + message + "\", \"dm\":false}";
			broadcast(msgJson);
		}
	}


	@OnClose
	public void onClose(Session session) throws IOException {
		logger.info("Entered into Close");

    // remove the user connection information
		String username = sessionUsernameMap.get(session);
		sessionUsernameMap.remove(session);
		usernameSessionMap.remove(username);

    // broadcase that the user disconnected
		String message = username + " disconnected";
		broadcast(message);

		// broadcast updated user list
		broadcastUserList();
	}


	@OnError
	public void onError(Session session, Throwable throwable) {
		// Do error handling here
		logger.info("Entered into Error");
		throwable.printStackTrace();
	}


	private void sendMessageToPArticularUser(String username, String message) {
		try {
			usernameSessionMap.get(username).getBasicRemote().sendText(message);
		} 
    catch (IOException e) {
			logger.info("Exception: " + e.getMessage().toString());
			e.printStackTrace();
		}
	}


	private void broadcast(String message) {
		sessionUsernameMap.forEach((session, username) -> {
			try {
				session.getBasicRemote().sendText(message);
			} 
      catch (IOException e) {
				logger.info("Exception: " + e.getMessage().toString());
				e.printStackTrace();
			}

		});

	}
	

  // Gets the Chat history from the repository
	private String getChatHistory() {
		List<Message> messages = msgRepo.findAll();
    
    // convert the list to a string of JSON messages
		StringBuilder sb = new StringBuilder();
		if(messages != null && messages.size() != 0) {
			for (Message message : messages) {
				sb.append("{\"type\":\"message\", \"id\":").append(message.getId())
				  .append(", \"username\":\"").append(message.getUserName())
				  .append("\", \"content\":\"").append(message.getContent().replace("\"", "\\\""))
				  .append("\", \"dm\":false}\n");
			}
		}
		// Also send all reactions
		List<Reaction> reactions = reactionRepo.findAll();
		if(reactions != null && reactions.size() != 0) {
			for (Reaction reaction : reactions) {
				sb.append("{\"type\":\"reaction\", \"messageId\":").append(reaction.getMessageId())
				  .append(", \"username\":\"").append(reaction.getUserName())
				  .append("\", \"reactionType\":\"").append(reaction.getReactionType().replace("\"", "\\\""))
				  .append("\"}\n");
			}
		}
		return sb.toString();
	}

	private void broadcastUserList() {
		String userList = "USER_LIST:" + String.join(",", usernameSessionMap.keySet());
		broadcast(userList);
	}

} // end of Class
