var ws;
var seenJoinMessages = new Set();

function getTimestamp() {
    var now = new Date();
    return now.toLocaleTimeString(); // e.g., "2:53:13 PM"
}

function connect() {
    var username = document.getElementById("username").value;
    var wsserver = document.getElementById("wsserver").value;
    var url = wsserver + username;

    ws = new WebSocket(url);

    ws.onmessage = function(event) {
        var log = document.getElementById("log");
        var data = event.data;

        // Ignore your own messages (already logged as "You:")
        if (data.startsWith(username + ":")) return;

        // Prevent duplicate "User has Joined" messages
        if (data.includes("has Joined the Chat")) {
            if (seenJoinMessages.has(data)) return;
            seenJoinMessages.add(data);
        }

        log.value += "[" + getTimestamp() + "] " + data + "\n";
        log.scrollTop = log.scrollHeight;
    };

    ws.onopen = function(event) {
        var log = document.getElementById("log");
        log.value += "[" + getTimestamp() + "] Connected to " + event.currentTarget.url + "\n";
        log.scrollTop = log.scrollHeight;
    };

    ws.onerror = function(event) {
        var log = document.getElementById("log");
        log.value += "[" + getTimestamp() + "] WebSocket error\n";
        log.scrollTop = log.scrollHeight;
    };

    ws.onclose = function(event) {
        var log = document.getElementById("log");
        log.value += "[" + getTimestamp() + "] Connection closed\n";
        log.scrollTop = log.scrollHeight;
    };
}

function send() {
    var content = document.getElementById("msg").value;
    var username = document.getElementById("username").value;

    if (ws && ws.readyState === WebSocket.OPEN) {
        ws.send(content);

        // Log your own message locally
        var log = document.getElementById("log");
        log.value += "[" + getTimestamp() + "] You: " + content + "\n";
        log.scrollTop = log.scrollHeight;

        document.getElementById("msg").value = ""; // clear input
    } else {
        alert("WebSocket is not connected.");
    }
}
