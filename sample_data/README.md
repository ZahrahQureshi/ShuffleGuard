# Desktop demo sample files

These samples are copied from repository sources rather than generated mock
documents.

- `text/alice_adventures_excerpt.txt` is the checked-in Lewis Carroll excerpt
  from `corpus/phase05/public_domain/alice_adventures_excerpt.txt`.
- `text/alice_paragraphs_reordered.txt` contains the same nine paragraphs in a
  hand-selected order: paragraph groups 1, 3, 2, 5, 4, 7, 6, 8 after the title
  and author lines. The content is unchanged.
- `text/alice_paragraphs_reversed.txt` contains all nine source paragraphs in
  reverse order, with paragraph text unchanged.
- `text/shuffleguard_claims.md` and `text/shuffleguard_threat_model.md` are
  copies of the real project documents under `docs/`.
- `java/FilterWriter.java` is the OpenJDK 17 source from the Phase 5 corpus.
- `java/FilterWriter_reordered_renamed.java` is a demo derivative of that
  source. It reorders `close` and `flush` and renames parameters in its write
  methods. The original OpenJDK copyright and license header is retained.
- `java/Writer.java` is the OpenJDK 17 `java.io.Writer` source from the Phase 5
  corpus. `Writer_reordered_renamed.java` moves the outer `write(int)` method
  after `append(char)` and renames its `c` and `cbuf` parameters. Its original
  copyright and license header is retained.
- `java/Writer_methods_reversed.java` moves the 13 outer method/constructor
  members to the end of the class in reverse source order. Their bodies and
  original Javadoc are retained; the file includes a comment marking it as a
  demo variant.

Consult the original notices and licenses before redistributing the JDK
sample. The Phase 5 corpus README records source and license context.
