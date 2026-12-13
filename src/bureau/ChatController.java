package bureau;

import java.io.IOException;
import java.security.Principal;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.jooq.exception.IntegrityConstraintViolationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/v1")
class ChatController {
    record Prompt(String content) {}

    private final ConversationRepository chats;
    private final ChatModel model;
    private final int maxInputBytes;
    private final Set<String> active = ConcurrentHashMap.newKeySet();

    ChatController(ConversationRepository chats, ChatModel model,
                   @Value("${bureau.max-input-bytes:65536}") int maxInputBytes) {
        this.chats = chats;
        this.model = model;
        if (maxInputBytes < 1) throw new IllegalArgumentException("Input limit must be positive");
        this.maxInputBytes = maxInputBytes;
    }

    @GetMapping("/me")
    String identity(Principal user) {
        return user.getName();
    }

    @ExceptionHandler(ResponseStatusException.class)
    ProblemDetail error(ResponseStatusException error) {
        return error.getBody();
    }

    @GetMapping("/chats")
    List<String> list(Principal user) {
        return chats.list(user.getName());
    }

    @PostMapping("/chats")
    String create(Principal user) {
        return chats.create(user.getName());
    }

    @GetMapping("/chats/recent")
    List<ChatSummary> recent(Principal user) {
        return chats.recent(user.getName());
    }

    @GetMapping("/chats/{id}")
    List<Message> history(Principal user, @PathVariable String id) {
        if (!chats.owns(user.getName(), id)) throw new ResponseStatusException(NOT_FOUND);
        return chats.history(id);
    }

    @GetMapping("/chats/{id}/turns")
    List<Turn> turns(Principal user, @PathVariable String id) {
        if (!chats.owns(user.getName(), id)) throw new ResponseStatusException(NOT_FOUND);
        return chats.turns(id);
    }

    @PostMapping("/chats/{id}")
    String send(Principal user, @PathVariable String id, @RequestBody Prompt prompt) {
        if (prompt.content() == null || prompt.content().isBlank()) throw new ResponseStatusException(BAD_REQUEST);
        if (!chats.owns(user.getName(), id)) throw new ResponseStatusException(NOT_FOUND);
        if (!active.add(id)) throw new ResponseStatusException(CONFLICT, "A reply is already in progress");
        try {
            var context = new ArrayList<>(chats.history(id));
            int position = context.size();
            context.add(new Message("user", prompt.content()));
            byte[] input = CodexChat.input(context);
            if (input.length > maxInputBytes) {
                throw new ResponseStatusException(CONTENT_TOO_LARGE, "Shorten the message or start a new chat");
            }
            Instant started = Instant.now();
            long startNanos = System.nanoTime();
            ModelReply reply = invoke(input);
            long duration = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
            try {
                chats.record(id, position, prompt.content(), reply, started, duration);
            } catch (IntegrityConstraintViolationException e) {
                chats.record(id, position, null, reply.failed("stale_turn"), started, duration);
                throw new ResponseStatusException(CONFLICT);
            }
            if ("interrupted".equals(reply.error())) throw new ResponseStatusException(SERVICE_UNAVAILABLE);
            if (reply.error() != null) throw new ResponseStatusException(BAD_GATEWAY);
            return reply.text();
        } finally {
            active.remove(id);
        }
    }

    private ModelReply invoke(byte[] input) {
        try {
            ModelReply reply = model.reply(input);
            if (reply.error() == null && (reply.text() == null || reply.text().isBlank())) {
                return reply.failed("empty_reply");
            }
            return reply;
        } catch (IOException e) {
            return ModelReply.failure("provider_io");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ModelReply.failure("interrupted");
        }
    }
}
