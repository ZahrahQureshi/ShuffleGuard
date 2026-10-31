package shuffleguard.corpus;

import shuffleguard.core.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

public final class CorpusLoader {
    private CorpusLoader() {}

    public static List<Document> load(Path root, Tokenizer tokenizer, Set<String> extensions) throws IOException {
        List<Document> docs = new ArrayList<>();
        if (!Files.isDirectory(root)) return docs;
        try (Stream<Path> paths = Files.walk(root)) {
            paths.filter(Files::isRegularFile).filter(p -> extensions.contains(extension(p)))
                    .sorted().forEach(p -> {
                        try {
                            String raw = Files.readString(p, StandardCharsets.UTF_8);
                            List<String> tokens = tokenizer.tokenize(raw);
                            if (tokens.size() >= 20) docs.add(new Document(root.relativize(p).toString().replace('\\','/'), p.toString(), tokens));
                        } catch (IOException ignored) { }
                    });
        }
        return docs;
    }

    private static String extension(Path p) {
        String n = p.getFileName().toString(); int dot = n.lastIndexOf('.');
        return dot < 0 ? "" : n.substring(dot).toLowerCase(Locale.ROOT);
    }
}
