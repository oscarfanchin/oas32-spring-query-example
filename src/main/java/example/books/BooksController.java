package example.books;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/books")
class BooksController {

    private final BookRepository books;

    BooksController(BookRepository books) {
        this.books = books;
    }

    @GetMapping
    List<Book> list() {
        return books.findAll();
    }

    @GetMapping("/{id}")
    Book get(@PathVariable long id) {
        return books.findById(id).orElseThrow(() -> notFound(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ResponseEntity<Book> create(@Valid @RequestBody BookInput input) {
        Book book = books.create(input.title(), input.author());
        return ResponseEntity.created(URI.create("/books/" + book.id())).body(book);
    }

    @PutMapping("/{id}")
    Book update(@PathVariable long id, @Valid @RequestBody BookInput input) {
        if (!books.update(id, input.title(), input.author())) {
            throw notFound(id);
        }
        return new Book(id, input.title(), input.author());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        if (!books.delete(id)) {
            throw notFound(id);
        }
    }

    @QueryMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    List<Book> search(@RequestBody BookSearch filters) {
        return books.search(filters.title(), filters.author());
    }

    private ResponseStatusException notFound(long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Book " + id + " not found");
    }

    record BookInput(@NotBlank @Size(max = 255) String title,
                     @NotBlank @Size(max = 255) String author) {
    }

    record BookSearch(String title, String author) {
    }
}
