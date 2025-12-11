package onetoone.Books;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import onetoone.Authors.Author;
import onetoone.Authors.AuthorRepository;

@RestController
public class BookController {

    @Autowired
    BookRepository bookRepository;

    @Autowired
    AuthorRepository authorRepository;

    private String success = "{\"message\":\"success\"}";
    private String failure = "{\"message\":\"failure\"}";

    @GetMapping("/books")
    List<Book> getAllBooks() {
        return bookRepository.findAll();
    }

    @GetMapping("/books/{id}")
    Book getBookById(@PathVariable int id) {
        return bookRepository.findById(id);
    }

    @PostMapping("/books")
    String createBook(@RequestBody Book book) {
        if (book == null) return failure;
        bookRepository.save(book);
        return success;
    }

    @PutMapping("/books/{id}")
    Book updateBook(@PathVariable int id, @RequestBody Book request) {
        Book book = bookRepository.findById(id);
        if (book == null) return null;
        bookRepository.save(request);
        return bookRepository.findById(id);
    }

    @DeleteMapping("/books/{id}")
    String deleteBook(@PathVariable int id) {
        // Remove the reference in Author first
        Author author = authorRepository.findByBook_Id(id);
        if (author != null) {
            author.setBook(null);
            authorRepository.save(author);
        }

        bookRepository.deleteById(id);
        return success;
    }
}
