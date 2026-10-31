package shuffleguard.hashing;

public record NormalizationOptions(
        boolean mapIdentifiers,
        boolean stripCommentsWhitespace,
        boolean collapseLiterals,
        boolean lowercaseText,
        boolean stripPunctuation,
        boolean removeStopwords
) {
    public static NormalizationOptions standard() {
        return new NormalizationOptions(true,true,true,true,true,false);
    }
}
