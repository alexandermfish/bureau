package bureau;

import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.ConfigurableWebServerApplicationContext;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

final class TestServer implements AutoCloseable {
    private final ConfigurableWebServerApplicationContext context;

    TestServer(Path file, String token, ChatModel model) {
        this(file, token, model, 65536);
    }

    TestServer(Path file, String token, ChatModel model, int limit) {
        context = (ConfigurableWebServerApplicationContext) new SpringApplicationBuilder(Server.class)
            .initializers(application -> application.getBeanFactory().registerSingleton("testModel", model))
            .run("--server.port=0", "--bureau.db=" + file, "--bureau.token=" + token,
                 "--bureau.max-input-bytes=" + limit, "--logging.level.root=WARN");
    }

    int port() {
        return context.getWebServer().getPort();
    }

    List<String> apiRoutes() {
        var routes = new TreeSet<String>();
        var mapping = context.getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class);
        for (var route : mapping.getHandlerMethods().keySet()) {
            for (var path : route.getPatternValues()) {
                if (path.startsWith("/api/v1/")) {
                    for (var method : route.getMethodsCondition().getMethods()) routes.add(method + " " + path);
                }
            }
        }
        return List.copyOf(routes);
    }

    public void close() {
        context.close();
    }
}
