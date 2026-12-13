package bureau;

import java.security.Principal;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class Activity {
    static final int RECENT_LIMIT = 32;

    record Item(UUID requestId, String action, Instant startedAt, String state, long elapsedMs,
                String result, String conversation, String turns) {}

    private record Request(UUID id, Instant startedAt, long startNanos, String owner,
                           String chat, Item completed) {
        Request finish(boolean success) {
            return new Request(id, startedAt, startNanos, owner, chat,
                item(success ? "succeeded" : "failed", System.nanoTime()));
        }

        Item item(String state, long now) {
            long elapsed = TimeUnit.NANOSECONDS.toMillis(now - startNanos);
            return new Item(id, "chat", startedAt, state, elapsed, "conversation", chat, chat + "/turns");
        }
    }

    // One entry per in-flight synchronous POST, plus the last RECENT_LIMIT completions.
    private final LinkedHashMap<UUID, Request> requests = new LinkedHashMap<>();
    private final ArrayDeque<UUID> recent = new ArrayDeque<>();
    // Writers publish an immutable view. Polls never acquire the writer lock.
    private volatile List<Request> snapshot = List.of();

    synchronized UUID start(String owner, String chat) {
        var request = new Request(UUID.randomUUID(), Instant.now(), System.nanoTime(), owner, chat, null);
        requests.put(request.id, request);
        snapshot = List.copyOf(requests.reversed().values());
        return request.id;
    }

    synchronized void finish(UUID id, boolean success) {
        requests.put(id, requests.get(id).finish(success));
        recent.addLast(id);
        if (recent.size() > RECENT_LIMIT) requests.remove(recent.removeFirst());
        snapshot = List.copyOf(requests.reversed().values());
    }

    @GetMapping("/api/v1/activity")
    List<Item> list(Principal user) {
        String owner = user.getName();
        var view = snapshot;
        long now = System.nanoTime();
        var items = new ArrayList<Item>(view.size());
        for (var request : view) {
            if (request.owner.equals(owner)) {
                items.add(request.completed == null ? request.item("running", now) : request.completed);
            }
        }
        return items;
    }
}
