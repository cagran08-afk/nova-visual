package dev.nova.visuals.util;

/** Детектор фронта нажатия (false -> true). */
public final class Edge {
    private boolean prev;
    public Edge(boolean initial) { this.prev = initial; }
    public boolean fire(boolean now) { boolean r = now && !prev; prev = now; return r; }
}
