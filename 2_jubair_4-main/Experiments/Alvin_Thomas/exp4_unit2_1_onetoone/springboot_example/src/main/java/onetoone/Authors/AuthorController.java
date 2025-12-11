package onetoone.Authors;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import onetoone.Books.Book;
import onetoone.Books.BookRepository;

@RestController
public class AuthorController {

    @Autowired
    AuthorRepository authorRepository;

    @Autowired
    BookRepository bookRepository;

    private String success = "{\"message\":\"success\"}";
    private String failure = "{\"message\":\"failure\"}";

    @GetMapping("/authors")
    List<Author> getAllAuthors() {
        return authorRepository.findAll();
    }

    @GetMapping("/authors/{id}")
    Author getAuthorById(@PathVariable int id) {
        return authorRepository.findById(id);
    }

    @PostMapping("/authors")
    String createAuthor(@RequestBody Author author) {
        if (author == null) return failure;
        authorRepository.save(author);
        return success;
    }

    @PutMapping("/authors/{id}")
    Author updateAuthor(@PathVariable int id, @RequestBody Author request) {
        Author author = authorRepository.findById(id);
        if (author == null) throw new RuntimeException("Author not found");
        if (author.getId() != id) throw new RuntimeException("Path id mismatch");
        authorRepository.save(request);
        return authorRepository.findById(id);
    }

    @PutMapping("/authors/{authorId}/books/{bookId}")
    String assignBookToAuthor(@PathVariable int authorId, @PathVariable int bookId) {
        Author author = authorRepository.findById(authorId);
        Book book = bookRepository.findById(bookId);
        if (author == null || book == null) return failure;
        author.setBook(book);
        book.setAuthor(author);
        authorRepository.save(author);
        return success;
    }

    @DeleteMapping("/authors/{id}")
    String deleteAuthor(@PathVariable int id) {
        authorRepository.deleteById(id);
        return success;
    }
}
