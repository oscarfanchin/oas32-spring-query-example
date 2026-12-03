# OpenAPI 3.2 QUERY with Spring MVC

A small book catalog backed by an in-memory H2 database. The example uses Spring Boot 4.2.0, Spring Framework 7.1, the standard springdoc 3.2.1 starter, and the [Jackson 3 Swagger builds](https://github.com/khayashi4337/oas32-maven-repo). It uses `swagger-core:3.0.1-oas32.1` at runtime and `swagger-parser:2.1.50-oas32.2` in the tests.

## Run

Requires Java 17+ and Maven.

```sh
mvn spring-boot:run
```

H2 starts with two books and resets when the process restarts.

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/books` | List books |
| GET | `/books/{id}` | Read a book |
| POST | `/books` | Create a book from a JSON title and author |
| PUT | `/books/{id}` | Replace a book's title and author |
| DELETE | `/books/{id}` | Delete a book |
| QUERY | `/books` | Search by title and/or author using a JSON body |

```sh
curl -X QUERY http://localhost:8080/books -H 'Content-Type: application/json' -d '{"author":"tolkien"}'
curl http://localhost:8080/v3/api-docs -o openapi.json
```

Use `curl.exe` explicitly in PowerShell if `curl` is aliased. The YAML document is available at `/v3/api-docs.yaml` and Swagger UI at [`/swagger-ui.html`](http://localhost:8080/swagger-ui.html).

[`@QueryMapping`](src/main/java/example/books/QueryMapping.java) composes Spring MVC's `@RequestMapping(method = RequestMethod.QUERY)`. [`LocalOpenApi32Configuration`](src/main/java/example/books/LocalOpenApi32Configuration.java) reuses the operations that springdoc builds for annotated MVC controllers, attaches QUERY operations to their paths, and selects the Swagger 3.2 writers. The `springdoc.api-docs.version` property keeps its default value.

`mvn test` exercises CRUD and QUERY through Spring MVC with MockMvc, parses both OpenAPI documents, and writes them to `target/openapi.json` and `target/openapi.yaml`.

If the Windows JDK fails to start Tomcat with `Unable to establish loopback connection`, build the JAR and run it with this PowerShell command. It uses TCP loopback for the JDK selector in this environment.

```powershell
mvn package
java "-Djdk.net.unixdomain.tmpdir=$PWD\target\unused-unix-socket-directory" -jar target/oas32-spring-query-example-0.0.1-SNAPSHOT.jar
```
