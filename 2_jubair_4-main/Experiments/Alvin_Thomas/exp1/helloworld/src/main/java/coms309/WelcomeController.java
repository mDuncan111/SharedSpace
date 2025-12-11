package coms309;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class WelcomeController {

    @GetMapping("/")
    public String welcome() {
        return """
                <h1>Hello and welcome to COMS 309</h1>
                <p>My name is Alvin Thomas, and I am a Software Engineering major at Iowa State University.</p>
                
                <pre>
<span style='color: #ff6b35;'> o</span><span style='color: #4ecdc4;'>/</span>
<span style='color: #45b7d1;'>/</span><span style='color: #96ceb4;'>|</span>
<span style='color: #feca57;'>/ \\</span>
                </pre>
                
                <h2>Counter:</h2>
                <button onclick="increment()">Click Me</button>
                <p id="counter">0</p>

                <script>
                    let count = 0;
                    function increment() {
                        count++;
                        document.getElementById("counter").innerText = count;
                    }
                </script>
                """;
    }

    @GetMapping("/{name}")
    public String welcome(@PathVariable String name) {
        return "<h2>🎉 Hello and welcome to COMS 309: <span style='color: #ff6b35; text-shadow: 2px 2px 4px #000;'>"
                + name.toUpperCase() + "</span> 🎉</h2>"
                + "<pre>  ★ ★ ★ ★ ★ ★\n"
                + "   Good Luck!\n"
                + "  ★ ★ ★ ★ ★ ★</pre>";
    }
}
