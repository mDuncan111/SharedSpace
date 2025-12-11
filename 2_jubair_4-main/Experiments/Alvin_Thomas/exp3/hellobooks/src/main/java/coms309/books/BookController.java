package coms309.books;

import org.springframework.web.bind.annotation.*;


import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Controller used to showcase Create and Read from a LIST
 *
 * @author Vivek Bengre
 */

@RestController
public class BookController {

    // Note that there is only ONE instance of PeopleController in 
    // Springboot system.
    HashMap<String, Book> bookList = new HashMap<>();

    //CRUDL (create/read/update/delete/list)
    // use POST, GET, PUT, DELETE, GET methods for CRUDL

    // THIS IS THE LIST OPERATION
    // gets all the books in the list and returns it in JSON format
    // This controller takes no input.
    // Springboot automatically converts the list to JSON format 
    // in this case because of @ResponseBody
    // Note: To LIST, we use the GET method
    @GetMapping("/books")
    public HashMap<String, Book> getAllBooks() {
        return bookList;
    }

    // THIS IS THE CREATE OPERATION
    // springboot automatically converts JSON input into a book object and
    // the method below enters it into the list.
    // It returns a string message in THIS example.
    // in this case because of @ResponseBody
    // Note: To CREATE we use POST method
    @PostMapping("/books")
    public String createBook(@RequestBody Book book) {
        System.out.println(book);
        bookList.put(book.getTitle(), book);
        return "New book " + book.getTitle() + " Saved";
    }

    // THIS IS THE READ OPERATION
    // Springboot gets the PATHVARIABLE from the URL
    // We extract the book from the HashMap.
    // springboot automatically converts Book to JSON format when we return it
    // in this case because of @ResponseBody
    // Note: To READ we use GET method
    @GetMapping("/books/{title}")
    public Book getBook(@PathVariable String title) {
        Book b = bookList.get(title);
        return b;
    }

    // THIS IS A GET METHOD
    // RequestParam is expected from the request under the key "search"
    // returns all books that contains value passed to the key "search"
    @GetMapping("/books/contains")
    public List<Book> getBookByParam(@RequestParam("search") String search) {
        List<Book> res = new ArrayList<>();
        for (Book b : bookList.values()) {
            if (b.getTitle().contains(search) || b.getAuthor().contains(search) ||
                    b.getISBN().contains(search) || b.getPublisher().contains(search))
                res.add(b);
        }
        return res;
    }

    // THIS IS THE UPDATE OPERATION
    // We extract the book from the HashMap and modify it.
    // Springboot automatically converts the Book to JSON format
    // Springboot gets the PATHVARIABLE from the URL
    // Here we are returning what we sent to the method
    // in this case because of @ResponseBody
    // Note: To UPDATE we use PUT method
    @PutMapping("/books/{title}")
    public Book updateBook(@PathVariable String title, @RequestBody Book b) {
        bookList.replace(title, b);
        return bookList.get(title);
    }

    // UPDATE using RequestParam and ResponseBody with alternate style of declaring params
    @PutMapping(
            value = "/books",
            params = {"title"}
    )
    public Book updateBook2(@RequestParam("title") String title, @RequestBody Book b) {
        bookList.replace(title, b);
        return bookList.get(title);
    }

    // THIS IS THE DELETE OPERATION
    // Springboot gets the PATHVARIABLE from the URL
    // We return the entire list -- converted to JSON
    @DeleteMapping("/books/{title}")
    public HashMap<String, Book> deleteBook(@PathVariable String title) {
        bookList.remove(title);
        return bookList;
    }

    //Get list of books written by an author
    @GetMapping("/books/author/{author}")
    public List<Book> getBooksByAuthor(@PathVariable String author) {
        List<Book> res = new ArrayList<>();
        if (author == null || author.isEmpty()) return res;
        String lower = author.toLowerCase();
        for (Book b : bookList.values()) {
            if (b.getAuthor() != null && b.getAuthor().toLowerCase().contains(lower)) {
                res.add(b);
            }
        }
        return res;
    }

    // Returns the number of people in the list
    @GetMapping("/books/count")
    public int getNumberOfBooks() {
        return bookList.size();
    }

    // Returns the current server time
    @GetMapping("/time")
    public String getCurrentTime() {
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return now.format(formatter);
    }

    // Get list of books published by a specific publisher
    @GetMapping("/books/publisher/{publisher}")
    public List<Book> getBooksByPublisher(@PathVariable String publisher) {
        List<Book> res = new ArrayList<>();
        if (publisher == null || publisher.isEmpty()) return res;
        String lower = publisher.toLowerCase();
        for (Book b : bookList.values()) {
            if (b.getPublisher() != null && b.getPublisher().toLowerCase().contains(lower)) {
                res.add(b);
            }
        }
        return res;
    }

    // Deletes all books
    @DeleteMapping("/books")
    public String deleteAllBooks() {
        bookList.clear();
        return "All books have been deleted";
    }
}


