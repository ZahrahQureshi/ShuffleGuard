package shuffleguard.dp;

import java.util.List;

public record LcsAlignment(List<IndexMatch> matches, long peakWorkspaceBytes) {
    public LcsAlignment { matches=List.copyOf(matches); }
    public int length() { return matches.size(); }
}
