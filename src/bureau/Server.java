package bureau;

import java.io.IOException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import org.jooq.DSLContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DefaultOAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.BadOpaqueTokenException;
import org.springframework.security.web.SecurityFilterChain;

import static java.nio.charset.StandardCharsets.UTF_8;

@SpringBootApplication
public class Server {
    public static void main(String[] args) {
        SpringApplication.run(Server.class, args);
    }

    @Bean
    DSLContext database(@Value("${bureau.db:.bureau/bureau.db}") Path database) throws SQLException, IOException {
        return Database.open(database);
    }

    @Bean
    @ConditionalOnMissingBean(ChatModel.class)
    ChatModel chatModel() {
        return new CodexChat();
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, @Value("${bureau.token}") String token) {
        if (token.isBlank()) throw new IllegalArgumentException("Set BUREAU_TOKEN");
        byte[] expected = token.getBytes(UTF_8);
        return http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(requests -> requests.anyRequest().authenticated())
            .oauth2ResourceServer(resource -> resource.opaqueToken(opaque -> opaque.introspector(candidate -> {
                if (!MessageDigest.isEqual(expected, candidate.getBytes(UTF_8))) {
                    throw new BadOpaqueTokenException("Invalid Bureau token");
                }
                return new DefaultOAuth2AuthenticatedPrincipal("Alex", Map.of("sub", "Alex"), List.of());
            }))).build();
    }
}
