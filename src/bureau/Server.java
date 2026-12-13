package bureau;

import java.security.MessageDigest;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DefaultOAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.BadOpaqueTokenException;
import org.springframework.security.web.SecurityFilterChain;

import static java.nio.charset.StandardCharsets.UTF_8;

@SpringBootApplication
@RestController
public class Server {
    public static void main(String[] args) {
        SpringApplication.run(Server.class, args);
    }

    @GetMapping("/api/v1/me")
    String identity(Principal user) {
        return user.getName();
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
