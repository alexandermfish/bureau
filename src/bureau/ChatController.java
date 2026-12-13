package bureau;

import java.io.IOException;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.jooq.exception.IntegrityConstraintViolationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.*;

interface ChatModel {
    String reply(byte[] prompt) throws IOException, InterruptedException;
}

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
            String reply = model.reply(input);
            if (reply == null || reply.isBlank()) throw new ResponseStatusException(BAD_GATEWAY);
            chats.append(id, position, prompt.content(), reply);
            return reply;
        } catch (IntegrityConstraintViolationException e) {
            throw new ResponseStatusException(CONFLICT);
        } catch (IOException e) {
            throw new ResponseStatusException(BAD_GATEWAY);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(SERVICE_UNAVAILABLE);
        } finally {
            active.remove(id);
        }
    }
}
