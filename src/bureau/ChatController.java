package bureau;

import java.io.IOException;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import org.jooq.exception.IntegrityConstraintViolationException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.*;

interface ChatModel {
    String reply(List<Message> history) throws IOException, InterruptedException;
}

@RestController
@RequestMapping("/api/v1")
class ChatController {
    record Prompt(String content) {}

    private final ConversationRepository chats;
    private final ChatModel model;

    ChatController(ConversationRepository chats, ChatModel model) {
        this.chats = chats;
        this.model = model;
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

    @GetMapping("/chats/{id}")
    List<Message> history(Principal user, @PathVariable String id) {
        if (!chats.owns(user.getName(), id)) throw new ResponseStatusException(NOT_FOUND);
        return chats.history(id);
    }

    @PostMapping("/chats/{id}")
    String send(Principal user, @PathVariable String id, @RequestBody Prompt prompt) {
        if (prompt.content() == null || prompt.content().isBlank()) throw new ResponseStatusException(BAD_REQUEST);
        var context = new ArrayList<>(history(user, id));
        int position = context.size();
        context.add(new Message("user", prompt.content()));
        try {
            String reply = model.reply(List.copyOf(context));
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
        }
    }
}
