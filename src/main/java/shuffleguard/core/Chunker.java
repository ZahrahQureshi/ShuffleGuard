package shuffleguard.core;

import java.util.List;

public interface Chunker {
    List<Block> chunk(Document document);
}
