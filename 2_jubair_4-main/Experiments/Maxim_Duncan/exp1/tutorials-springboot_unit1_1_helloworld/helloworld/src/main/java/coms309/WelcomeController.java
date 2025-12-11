
package coms309;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WelcomeController {

    // Simple home page
    @GetMapping("/")
    public String home() {
        return "Welcome to the Online Library!";
    }

    // Recommend a book based on genre (test in browser: /recommend?genre=fantasy)
    @GetMapping("/recommend")
    public String recommendBook(@RequestParam(defaultValue = "fiction") String genre) {
        return "We recommend checking out our top " + genre + " books!";
    }

    // Pretend "about" page
    @GetMapping("/about")
    public String about() {
        return "This is a sample library API created for COMS 309.";
    }
}