var ws;
var currentUsername = '';

function connect() {
    var username = document.getElementById("username").value;
    currentUsername = username;
    var wsserver = document.getElementById("wsserver").value;
    var url = wsserver + username;
    //var url = "ws://echo.websocket.org";

    ws = new WebSocket(url);

    ws.onmessage = function(event) { // Called when client receives a message from the server
        console.log(event.data);

        var messages = event.data.split('\n');
        for (var i = 0; i < messages.length; i++) {
            var msg = messages[i].trim();
            if (msg === '') continue;
            try {
                var data = JSON.parse(msg);
                if (data.type === 'message') {
                    displayMessage(data);
                } else if (data.type === 'reaction') {
                    addReaction(data);
                }
            } catch (e) {
                // Not JSON, handle as before
                if (msg.startsWith("USER_LIST:")) {
                    var users = msg.substring(10).split(",");
                    var usersDiv = document.getElementById("users");
                    usersDiv.innerHTML = "<h3>Online Users</h3>" + users.join(", ");
                } else {
                    // system message
                    var log = document.getElementById("log");
                    log.innerHTML += msg + "\n";
                }
            }
        }
    };

    ws.onopen = function(event) { // called when connection is opened
        var log = document.getElementById("log");
        log.innerHTML += "Connected to " + event.currentTarget.url + "\n";
    };
}

function displayMessage(data) {
    var log = document.getElementById("log");
    var messageDiv = document.createElement("div");
    messageDiv.className = "message";
    messageDiv.setAttribute("data-id", data.id);
    messageDiv.innerHTML = "<strong>" + data.username + ":</strong> " + data.content;

    // Add reaction buttons
    var reactionsDiv = document.createElement("div");
    reactionsDiv.className = "reactions";
    var thumbsUp = document.createElement("button");
    thumbsUp.innerHTML = "👍";
    thumbsUp.onclick = function() { reactToMessage(data.id, "👍"); };
    var heart = document.createElement("button");
    heart.innerHTML = "❤️";
    heart.onclick = function() { reactToMessage(data.id, "❤️"); };
    var laugh = document.createElement("button");
    laugh.innerHTML = "😂";
    laugh.onclick = function() { reactToMessage(data.id, "😂"); };
    var shocked = document.createElement("button");
    shocked.innerHTML = "👎";
    shocked.onclick = function() { reactToMessage(data.id, "👎"); };
    var sad = document.createElement("button");
    sad.innerHTML = "😭";
    sad.onclick = function() { reactToMessage(data.id, "😭"); };
    reactionsDiv.appendChild(thumbsUp);
    reactionsDiv.appendChild(heart);
    reactionsDiv.appendChild(laugh);
    reactionsDiv.appendChild(shocked);
    reactionsDiv.appendChild(sad);

    messageDiv.appendChild(reactionsDiv);
    log.appendChild(messageDiv);
    log.scrollTop = log.scrollHeight;
}

function addReaction(data) {
    var messageDiv = document.querySelector(".message[data-id='" + data.messageId + "']");
    if (messageDiv) {
        var reactionsDiv = messageDiv.querySelector(".reactions");
        if (!reactionsDiv) {
            reactionsDiv = document.createElement("div");
            reactionsDiv.className = "reactions";
            messageDiv.appendChild(reactionsDiv);
        }
        // Check if already has this reaction from this user
        var existing = reactionsDiv.querySelector(".reaction[data-type='" + data.reactionType + "'][data-user='" + data.username + "']");
        if (!existing) {
            var reactionSpan = document.createElement("span");
            reactionSpan.className = "reaction";
            reactionSpan.setAttribute("data-type", data.reactionType);
            reactionSpan.setAttribute("data-user", data.username);
            reactionSpan.innerHTML = data.reactionType + " (" + data.username + ")";
            reactionsDiv.appendChild(reactionSpan);
        }
    }
}

function reactToMessage(messageId, reactionType) {
    ws.send("REACT:" + messageId + ":" + reactionType);
}

function send() {  // this is how to send messages
    var content = document.getElementById("msg").value;
    ws.send(content);
    document.getElementById("msg").value = '';
}

function handleKeyPress(event) {
    if (event.key === 'Enter') {
        send();
        event.preventDefault(); // Prevent form submission or other default behavior
    }
}
