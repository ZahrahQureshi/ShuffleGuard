# LCS reference and Hirschberg alignment

For sequences A and B, the standard prefix recurrence is

`L[i,j] = L[i-1,j-1] + 1` when `A[i-1] = B[j-1]`, otherwise
`max(L[i-1,j], L[i,j-1])`. Filling the entire table takes `O(nm)` time and
stores `(n+1)(m+1)` integer cells. Backtracking yields an ordered alignment of
equal tokens whose length is `L[n,m]`.

Hirschberg splits A at its midpoint. Two rolling-row passes compute the LCS
lengths between the left half and every prefix of B, and between the right half
and every suffix of B. Choosing the split that maximizes the sum and recursing
on both halves recovers an alignment. The two passes visit `O(nm)` cells in
total at each recursion level, and subproblem areas halve in aggregate, giving
`O(nm)` total time. The score rows have length at most `min(n,m)+1` because
the implementation places the shorter input on the row dimension; they are
released before recursive calls. Auxiliary DP space is therefore
`O(min(n,m))`, excluding the required alignment output of size at most
`min(n,m)`.

The standard full-table implementation is kept as a reference. The Phase 7
experiment records the exact integer DP payload: the reference uses
`4(n+1)(m+1)` bytes, while Hirschberg tracks two live rows using
`8(min(n,m)+1)` bytes. These measurements exclude Java array headers, object
overhead, and the recovered alignment list; they are not process RSS.

Local alignment uses the Smith-Waterman recurrence with match `+2`, mismatch
`-1`, gap `-1`, and a zero floor. Traceback from the maximum cell returns a
local region. It is diagnostic evidence for edited copied regions; the final
coverage score counts only exact equal-token LCS matches from block pairs
accepted by Level 2.
