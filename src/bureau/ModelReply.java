package bureau;

import java.io.IOException;

interface ChatModel {
    ModelReply reply(byte[] prompt) throws IOException, InterruptedException;
}

record ModelReply(String text, String model, Long uncachedInputAndOutputTokens, String error) {
    static ModelReply failure(String error) {
        return new ModelReply(null, null, null, error);
    }

    ModelReply failed(String reason) {
        return new ModelReply(null, model, uncachedInputAndOutputTokens, reason);
    }
}
