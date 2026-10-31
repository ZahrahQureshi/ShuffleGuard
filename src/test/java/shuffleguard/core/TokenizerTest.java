package shuffleguard.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TokenizerTest {

    // ---------- TextTokenizer ----------

    @Test
    void textSplitsOnWhitespace() {
        Tokenizer t = new TextTokenizer();
        assertEquals(List.of("hello", "world", "foo", "bar"),
                t.tokenize("Hello, World! foo bar"));
    }

    @Test
    void textStripsAllPunctuation() {
        Tokenizer t = new TextTokenizer();
        // commas, exclamations, and apostrophes should disappear
        assertEquals(List.of("its", "fine"), t.tokenize("it's fine!"));
    }

    @Test
    void textEmptyAndBlankInput() {
        Tokenizer t = new TextTokenizer();
        assertTrue(t.tokenize("").isEmpty());
        assertTrue(t.tokenize("   ").isEmpty());
        assertNull(null); // null guard tested below
    }

    @Test
    void textNullInput() {
        Tokenizer t = new TextTokenizer();
        assertTrue(t.tokenize(null).isEmpty());
    }

    @Test
    void textModeIsText() {
        assertEquals(Tokenizer.Mode.TEXT, new TextTokenizer().mode());
    }

    @Test
    void textPreservesAlphanumericDigits() {
        Tokenizer t = new TextTokenizer();
        List<String> tokens = t.tokenize("chapter3 section4b");
        assertEquals(List.of("chapter3", "section4b"), tokens);
    }

    // ---------- CodeTokenizer ----------

    @Test
    void codeExtractsIdentifiers() {
        Tokenizer t = new CodeTokenizer();
        List<String> tokens = t.tokenize("int foo = 42;");
        assertTrue(tokens.contains("int"), "should contain 'int'");
        assertTrue(tokens.contains("foo"), "should contain 'foo'");
    }

    @Test
    void codeNormalizesNumbers() {
        Tokenizer t = new CodeTokenizer();
        List<String> tokens = t.tokenize("x = 3.14;");
        assertTrue(tokens.contains("NUM"), "numeric literal should become NUM");
        assertFalse(tokens.stream().anyMatch(tok -> tok.matches("\\d.*")),
                "raw digits should not appear");
    }

    @Test
    void codeNormalizesStringLiterals() {
        Tokenizer t = new CodeTokenizer();
        List<String> tokens = t.tokenize("String s = \"hello world\";");
        assertTrue(tokens.contains("STR"), "string literal should become STR");
    }

    @Test
    void codeNormalizesCharLiterals() {
        Tokenizer t = new CodeTokenizer();
        List<String> tokens = t.tokenize("char c = 'x';");
        assertTrue(tokens.contains("STR"), "char literal should become STR");
    }

    @Test
    void codeStripsLineComments() {
        Tokenizer t = new CodeTokenizer();
        List<String> tokens = t.tokenize("int x; // this is a comment\nint y;");
        // comment words should not appear
        assertFalse(tokens.contains("this"));
        assertFalse(tokens.contains("comment"));
        assertTrue(tokens.contains("int"));
    }

    @Test
    void codeStripsBlockComments() {
        Tokenizer t = new CodeTokenizer();
        List<String> tokens = t.tokenize("int /* hidden */ x;");
        assertFalse(tokens.contains("hidden"));
        assertTrue(tokens.contains("int"));
        assertTrue(tokens.contains("x"));
    }

    @Test
    void codeLowercasesIdentifiers() {
        Tokenizer t = new CodeTokenizer();
        List<String> tokens = t.tokenize("MyClass MyVar;");
        assertTrue(tokens.contains("myclass"));
        assertTrue(tokens.contains("myvar"));
    }

    @Test
    void codeModeIsCode() {
        assertEquals(Tokenizer.Mode.CODE, new CodeTokenizer().mode());
    }

    @Test
    void codeEmptyInput() {
        Tokenizer t = new CodeTokenizer();
        assertTrue(t.tokenize("").isEmpty());
        assertTrue(t.tokenize(null).isEmpty());
    }

    // ---------- Document and Block records ----------

    @Test
    void documentSizeMatchesTokenCount() {
        Document doc = new Document("d1", "test.txt", List.of("hello", "world"));
        assertEquals(2, doc.size());
    }

    @Test
    void documentTokensAreImmutable() {
        Document doc = new Document("d1", "test.txt", List.of("a", "b"));
        assertThrows(UnsupportedOperationException.class,
                () -> ((List<String>) doc.tokens()).add("c"));
    }

    @Test
    void blockRejectsInvertedRange() {
        assertThrows(IllegalArgumentException.class,
                () -> new Block("d1", 0, 5, 3, List.of("a")));
    }

    @Test
    void blockSizeMatchesTokens() {
        Block b = new Block("d1", 0, 0, 2, List.of("a", "b", "c"));
        assertEquals(3, b.size());
    }

    @Test
    void blockTokensAreImmutable() {
        Block b = new Block("d1", 0, 0, 1, List.of("a", "b"));
        assertThrows(UnsupportedOperationException.class,
                () -> ((List<String>) b.tokens()).add("c"));
    }
}
