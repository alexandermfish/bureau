package bureau;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

record Loop(String id, int version, List<String> steps) {}

record Snapshot(String observedOn, List<Option> options, List<Run> runs, Loop loop) {
    static Snapshot load(Path path) throws IOException {
        return new Gson().fromJson(Files.readString(path), Snapshot.class);
    }

    Run find(String id) {
        return runs.stream().filter(run -> run.id().equals(id)).findFirst().orElse(null);
    }
}
