# Phase 5 stability corpus

This corpus contains 320 Java source files extracted from the installed Eclipse
Temurin OpenJDK 17.0.20+10 `lib/src.zip`, plus a public-domain excerpt from
Lewis Carroll's *Alice's Adventures in Wonderland*.

OpenJDK files keep their original copyright and license headers. OpenJDK is
generally distributed under GPLv2 with the Classpath Exception, while some
individual files may carry other notices; consult each file header and the
OpenJDK license materials before reuse. The source archive came from Eclipse
Temurin. The selected file paths, sizes, and SHA-256 hashes are in
`jdk17_manifest.csv`.

The text file is an excerpt from Project Gutenberg eBook 11, *Alice's
Adventures in Wonderland*, by Lewis Carroll. The work is public domain in the
United States. Project Gutenberg's terms and trademark rules apply to its
edition and branding; this excerpt omits their branded header. The source is
<https://www.gutenberg.org/cache/epub/11/pg11.txt> and catalog record is
<https://www.gutenberg.org/ebooks/11>. Check local law before redistribution.

The Phase 5 experiment uses all eligible corpus files as the source pool and
selects distinct documents for the 100 seeded perturbation trials (no
replacement). Text coverage is limited to one book excerpt; this is a chunker
stability corpus, not a balanced language benchmark.
