package onetoone;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import onetoone.Books.Book;
import onetoone.Books.BookRepository;
import onetoone.Authors.Author;
import onetoone.Authors.AuthorRepository;

@SpringBootApplication
class Main {

    public static void main(String[] args) {
        SpringApplication.run(Main.class, args);
    }

    /**
     * Create 3 Authors with their Books
     *
     * @param authorRepository repository for the Author entity
     * @param bookRepository   repository for the Book entity
     *                        Creates a commandLine runner to enter dummy data into the database
     *                        Because of CascadeType.ALL in Author.java, associating a Book with an Author
     *                        automatically persists it in the database.
     */
    @Bean
    CommandLineRunner initAuthor(AuthorRepository authorRepository, BookRepository bookRepository) {
        return args -> {
            Author author1 = new Author("John", "john@somemail.com");
            Author author2 = new Author("Jane", "jane@somemail.com");
            Author author3 = new Author("Justin", "justin@somemail.com");

            Book book1 = new Book("Java Basics", "Programming", 300, 30.0);
            Book book2 = new Book("Spring Boot Guide", "Programming", 450, 50.0);
            Book book3 = new Book("Advanced JPA", "Programming", 600, 70.0);

            author1.setBook(book1);
            author2.setBook(book2);
            author3.setBook(book3);

            authorRepository.save(author1);
            authorRepository.save(author2);
            authorRepository.save(author3);
        };
    }
}
