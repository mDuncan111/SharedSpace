package coms309.books;


import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Provides the Definition/Structure for the book row
 *
 * @author Vivek Bengre
 */
@Getter // Lombok Shortcut for generating getter methods (Matches variable names set ie title -> getTitle)
@Setter // Similarly for setters as well
@NoArgsConstructor // Default constructor
public class Book {

    private String title;

    private String author;

    private String ISBN;

    private String publisher;

//    public Book(){
//
//    }

    public Book(String title, String author, String ISBN, String publisher){
        this.title = title;
        this.author = author;
        this.ISBN = ISBN;
        this.publisher = publisher;
    }


    /**
     * Getter and Setters below are technically redundant and can be removed.
     * They will be generated from the @Getter and @Setter tags above class
     */

    public String getTitle() {
        return this.title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return this.author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getISBN() {
        return this.ISBN;
    }

    public void setISBN(String ISBN) {
        this.ISBN = ISBN;
    }

    public String getPublisher() {
        return this.publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    @Override
    public String toString() {
        return title + " "
               + author + " "
               + ISBN + " "
               + publisher;
    }
}
