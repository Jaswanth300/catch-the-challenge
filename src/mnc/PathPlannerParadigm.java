package mnc;

import core.*;
import java.util.*;
import java.util.random.RandomGenerator;

/**
 * MNC Interview Paradigm 2: Shortest Path & Obstacle Navigation (Capgemini / McKinsey Solve).
 * Candidate computes the shortest valid step count from Start (S) to Target (T) avoiding blocked cells (X).
 */
public class PathPlannerParadigm extends MncAptitudeParadigm {

    private final int totalTrials;
    private final RandomGenerator rng;

    public PathPlannerParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.PATH_PLANNER, "Spatial Planning Index");
        this.totalTrials = Math.max(4, (int) Math.round(8 * scale));
        this.rng = rng;
    }

    @Override
    public String instructions() {
        return "Find the shortest number of orthogonal steps (up/down/left/right) from S to T avoiding X.";
    }

    @Override
    protected void refill(int block) {
        if (block > 1) return;
        for (int t = 0; t < totalTrials; t++) {
            int n = 4;
            int sr = 0, sc = 0, tr = n - 1, tc = n - 1;
            boolean[][] blocked = new boolean[n][n];
            int dist = -1;
            for (int attempt = 0; attempt < 30; attempt++) {
                blocked = new boolean[n][n];
                for (int i = 0; i < 4; i++) {
                    int r = rng.nextInt(n);
                    int c = rng.nextInt(n);
                    if ((r == sr && c == sc) || (r == tr && c == tc)) continue;
                    blocked[r][c] = true;
                }
                dist = bfs(n, blocked, sr, sc, tr, tc);
                if (dist >= 4) break;
            }
            if (dist < 0) {
                blocked = new boolean[n][n];
                dist = 6;
            }

            StringBuilder sb = new StringBuilder();
            for (int r = 0; r < n; r++) {
                for (int c = 0; c < n; c++) {
                    if (r == sr && c == sc) sb.append("S");
                    else if (r == tr && c == tc) sb.append("T");
                    else if (blocked[r][c]) sb.append("✕");
                    else sb.append("□");
                    if (c < n - 1) sb.append("  ");
                }
                if (r < n - 1) sb.append("\n");
            }

            Set<Integer> opts = new TreeSet<>();
            opts.add(dist);
            while (opts.size() < 4) {
                int cand = Math.max(2, dist + rng.nextInt(-2, 4));
                opts.add(cand);
            }
            List<String> optStrs = new ArrayList<>();
            for (int o : opts) optStrs.add(String.valueOf(o));

            pendingTrials.add(new Trial.Builder(id)
                    .condition("BFS_GRID")
                    .caption("Minimum steps from S to T (avoiding ✕ barriers)")
                    .stimulus(sb.toString())
                    .options(optStrs)
                    .correct(String.valueOf(dist))
                    .timeoutMs(16000)
                    .build());
        }
    }

    private int bfs(int n, boolean[][] blocked, int sr, int sc, int tr, int tc) {
        int[][] d = new int[n][n];
        for (int[] row : d) Arrays.fill(row, -1);
        ArrayDeque<int[]> q = new ArrayDeque<>();
        d[sr][sc] = 0;
        q.add(new int[]{sr, sc});
        int[] dr = {-1, 1, 0, 0};
        int[] dc = {0, 0, -1, 1};
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            if (cur[0] == tr && cur[1] == tc) return d[tr][tc];
            for (int k = 0; k < 4; k++) {
                int nr = cur[0] + dr[k], nc = cur[1] + dc[k];
                if (nr >= 0 && nr < n && nc >= 0 && nc < n && !blocked[nr][nc] && d[nr][nc] < 0) {
                    d[nr][nc] = d[cur[0]][cur[1]] + 1;
                    q.add(new int[]{nr, nc});
                }
            }
        }
        return -1;
    }
}
