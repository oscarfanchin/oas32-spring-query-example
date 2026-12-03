package example.books;

import java.nio.file.Files;
import java.nio.file.Path;

import io.swagger.v3.core.util.Json32;
import io.swagger.v3.core.util.Yaml32;
import io.swagger.v3.oas.models.SpecVersion;
import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

@SpringBootTest
@AutoConfigureMockMvc
class BooksApplicationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void createsFindsSearchesUpdatesAndDeletesABook() throws Exception {
        var list = send("GET", "/books", null);
        assertThat(list.getStatus()).isEqualTo(200);
        assertThat(list.getContentAsString()).contains("The Hobbit");

        var created = send("POST", "/books", """
                {"title":"A Wizard of Earthsea","author":"Ursula K. Le Guin"}
                """);
        assertThat(created.getStatus()).isEqualTo(201);
        String location = created.getHeader("Location");
        assertThat(location).startsWith("/books/");
        assertThat(send("GET", location, null).getContentAsString()).contains("A Wizard of Earthsea");

        var found = send("QUERY", "/books", """
                {"title":"wizard","author":"le guin"}
                """);
        assertThat(found.getStatus()).isEqualTo(200);
        var matches = Json32.mapper().readTree(found.getContentAsString());
        assertThat(matches.size()).isEqualTo(1);
        assertThat(matches.get(0).get("title").asString()).isEqualTo("A Wizard of Earthsea");

        var updated = send("PUT", location, """
                {"title":"Earthsea","author":"Ursula K. Le Guin"}
                """);
        assertThat(updated.getStatus()).isEqualTo(200);
        assertThat(send("GET", location, null).getContentAsString()).contains("\"title\":\"Earthsea\"");

        assertThat(send("DELETE", location, null).getStatus()).isEqualTo(204);
        assertThat(send("GET", location, null).getStatus()).isEqualTo(404);
    }

    @Test
    void publishesOpenApi32InJsonAndYaml() throws Exception {
        var json = send("GET", "/v3/api-docs", null);
        var yaml = send("GET", "/v3/api-docs.yaml", null);
        assertThat(json.getStatus()).isEqualTo(200);
        assertThat(yaml.getStatus()).isEqualTo(200);
        assertThat(Yaml32.mapper().readTree(yaml.getContentAsString())).isEqualTo(Json32.mapper().readTree(json.getContentAsString()));

        for (String document : new String[]{json.getContentAsString(), yaml.getContentAsString()}) {
            var result = new OpenAPIV3Parser().readContents(document, null, new ParseOptions());
            assertThat(result.getMessages()).isEmpty();
            var api = result.getOpenAPI();
            assertThat(api.getOpenapi()).isEqualTo("3.2.0");
            assertThat(api.getSpecVersion()).isEqualTo(SpecVersion.V32);
            var books = api.getPaths().get("/books");
            assertThat(books.getGet()).isNotNull();
            assertThat(books.getPost().getResponses()).containsKey("201");
            assertThat(books.getQuery().getOperationId()).isEqualTo("search");
            assertThat(books.getQuery().getRequestBody().getContent().get("application/json").getSchema().get$ref())
                    .isEqualTo("#/components/schemas/BookSearch");
            assertThat(books.getQuery().getResponses()).containsKey("200");
            assertThat(api.getPaths().get("/books/{id}").getDelete().getResponses()).containsKey("204");
        }

        Path output = Files.createDirectories(Path.of("target"));
        Files.writeString(output.resolve("openapi.json"), json.getContentAsString());
        Files.writeString(output.resolve("openapi.yaml"), yaml.getContentAsString());
    }

    private MockHttpServletResponse send(String method, String path, String json) throws Exception {
        var requestBuilder = request(HttpMethod.valueOf(method), path);
        if (json != null) {
            requestBuilder.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(requestBuilder).andReturn().getResponse();
    }
}
