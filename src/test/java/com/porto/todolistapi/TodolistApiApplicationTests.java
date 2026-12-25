package com.porto.todolistapi;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "server.address=127.0.0.1",
    "spring.datasource.url=jdbc:h2:mem:todolist_test;MODE=PostgreSQL",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class TodolistApiApplicationTests {

    @Test
    void contextLoads() {
    }


    @LocalServerPort
    int port;

    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> request(String method, String path, String json) throws Exception {
        var body = json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json);
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/tarefas" + path))
                .header("Content-Type", "application/json").method(method, body).build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void crudAndClientSuppliedId() throws Exception {
        var created = request("POST", "", """
            {"titulo":"synthetic-initial","descricao":"test","concluido":false}
            """);
        assertEquals(201, created.statusCode(), created.body());
        var matcher = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(created.body());
        assertTrue(matcher.find(), created.body());
        String id = matcher.group(1);
        var overwrite = request("POST", "", """
            {"titulo":"synthetic-updated","descricao":"test","concluido":true}
            """.strip().replaceFirst("\\{", "{\"id\":" + id + ","));
        assertEquals(400, overwrite.statusCode(), overwrite.body());
        assertTrue(request("GET", "/" + id, null).body().contains("synthetic-initial"));
        var update = request("PUT", "/" + id, """
            {"titulo":"synthetic-updated","descricao":"test","concluido":true}
            """);
        assertEquals(200, update.statusCode(), update.body());
        assertTrue(request("GET", "/" + id, null).body().contains("synthetic-updated"));
        assertTrue(request("DELETE", "/" + id, null).statusCode() / 100 == 2);
        var list = request("GET", "", null);
        assertEquals(200, list.statusCode());
        assertEquals("[]", list.body());
    }
}
