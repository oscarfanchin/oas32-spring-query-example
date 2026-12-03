package example.books;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
class BookRepository {

    private final JdbcClient jdbc;

    BookRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<Book> findAll() {
        return jdbc.sql("select id, title, author from books order by id")
                .query(Book.class)
                .list();
    }

    Optional<Book> findById(long id) {
        return jdbc.sql("select id, title, author from books where id = :id")
                .param("id", id)
                .query(Book.class)
                .optional();
    }

    List<Book> search(String title, String author) {
        return jdbc.sql("""
                select id, title, author from books
                where (:title = '' or locate(lower(:title), lower(title)) > 0)
                  and (:author = '' or locate(lower(:author), lower(author)) > 0)
                order by id
                """)
                .param("title", Objects.toString(title, ""))
                .param("author", Objects.toString(author, ""))
                .query(Book.class)
                .list();
    }

    Book create(String title, String author) {
        var key = new GeneratedKeyHolder();
        jdbc.sql("insert into books (title, author) values (:title, :author)")
                .param("title", title)
                .param("author", author)
                .update(key, "id");
        return new Book(Objects.requireNonNull(key.getKey()).longValue(), title, author);
    }

    boolean update(long id, String title, String author) {
        return jdbc.sql("update books set title = :title, author = :author where id = :id")
                .param("id", id)
                .param("title", title)
                .param("author", author)
                .update() == 1;
    }

    boolean delete(long id) {
        return jdbc.sql("delete from books where id = :id")
                .param("id", id)
                .update() == 1;
    }
}
