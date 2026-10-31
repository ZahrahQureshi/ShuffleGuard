package shuffleguard.inject;

// Parameters for one injection run. All fractions are in [0.0, 1.0].
public record RecipeParams(
        Recipe recipe,
        boolean shuffleBlocks,
        double renameFrac,   // fraction of identifiers / content-words to rename
        double junkFrac,     // fraction of junk tokens added (relative to original length)
        double deleteFrac,   // fraction of tokens deleted per block
        double editFrac      // fraction of tokens randomly replaced per block
) {

    public static RecipeParams shuffleOnly() {
        return new RecipeParams(Recipe.SHUFFLE_ONLY, true, 0.0, 0.0, 0.0, 0.0);
    }

    public static RecipeParams renameOnly() {
        return new RecipeParams(Recipe.RENAME_ONLY, false, 1.0, 0.0, 0.0, 0.0);
    }

    public static RecipeParams junkOnly() {
        return new RecipeParams(Recipe.JUNK_ONLY, false, 0.0, 0.20, 0.0, 0.0);
    }

    public static RecipeParams easy() {
        return new RecipeParams(Recipe.EASY, true, 0.0, 0.0, 0.05, 0.05);
    }

    public static RecipeParams medium() {
        return new RecipeParams(Recipe.MEDIUM, true, 0.50, 0.15, 0.05, 0.05);
    }

    public static RecipeParams hard() {
        return new RecipeParams(Recipe.HARD, true, 1.00, 0.25, 0.10, 0.10);
    }

    public static RecipeParams forRecipe(Recipe r) {
        return switch (r) {
            case SHUFFLE_ONLY -> shuffleOnly();
            case RENAME_ONLY  -> renameOnly();
            case JUNK_ONLY    -> junkOnly();
            case EASY         -> easy();
            case MEDIUM       -> medium();
            case HARD         -> hard();
        };
    }
}
