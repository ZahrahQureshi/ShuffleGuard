# Greedy weighted bipartite matching

The thresholded block graph has nonnegative edge weights. Greedy sorts edges
by decreasing weight and accepts an edge when both endpoints are still free.

## One-half guarantee

Let G be the matching returned by greedy and O an optimal matching. Each edge
of O either belongs to G or shares an endpoint with some edge selected by G;
otherwise that edge remained available when greedy finished, contradicting
maximality. Assign each edge of O to one such greedy edge. The assigned edge
has weight no greater than its greedy edge: if it was blocked by that greedy
edge, the latter was selected no later in the descending weight order.

At most two edges of O can be assigned to one edge of G, since a matching has
at most one edge incident to each of the greedy edge's two endpoints. Thus
`weight(O) <= 2 * weight(G)`, and greedy obtains at least half the optimal
weight. This also holds with deterministic tie-breaking. The argument requires
nonnegative weights and a maximal matching produced by scanning every edge.

## Tight example

For epsilon > 0, use two left and two right vertices and edges
`(L1,R1)=1`, `(L1,R2)=1-epsilon`, `(L2,R1)=1-epsilon`. Greedy takes the first
edge for total weight 1. The optimum takes the other two for `2(1-epsilon)`.
The ratio is `1 / (2(1-epsilon))`, which approaches 1/2 as epsilon approaches
zero. `MatchingTest.greedyRatioCanApproachOneHalf` checks this construction.

The Hopcroft-Karp implementation ignores weights and maximizes cardinality on
the same thresholded graph. The Hungarian implementation maximizes total
edge weight with zero-weight dummy assignments for unmatched vertices; it is
the weighted reference used in the experiment.
