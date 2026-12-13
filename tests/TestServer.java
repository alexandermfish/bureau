package bureau;

import java.nio.file.Path;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.ConfigurableWebServerApplicationContext;

final class TestServer implements AutoCloseable {
    private final ConfigurableWebServerApplicationContext context;

    TestServer(Path file, String token, ChatModel model) {
        context = (ConfigurableWebServerApplicationContext) new SpringApplicationBuilder(Server.class)
            .initializers(application -> application.getBeanFactory().registerSingleton("testModel", model))
            .run("--server.port=0", "--bureau.db=" + file, "--bureau.token=" + token,
                 "--logging.level.root=WARN");
    }

    int port() {
        return context.getWebServer().getPort();
    }

    public void close() {
        context.close();
    }
}
