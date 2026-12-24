package com.hp.sandbound;

import java.util.SplittableRandom;

final class PyramidMaze {
    private static final int WIDTH = 14, HEIGHT = 12;
    private final boolean[][] open = new boolean[32][32];

    PyramidMaze(long seed) {
        var random = new SplittableRandom(seed);
        int[] stack = new int[WIDTH * HEIGHT];
        int depth = 1;
        stack[0] = 7;
        open[16][6] = true;
        int[] neighbors = new int[4];
        while (depth > 0) {
            int cell = stack[depth-1], col = cell % WIDTH, row = cell / WIDTH;
            int x = 2+col*2, z = 6+row*2;
            int count = 0;
            if (col > 0 && !open[x-2][z]) neighbors[count++] = cell-1;
            if (col+1 < WIDTH && !open[x+2][z]) neighbors[count++] = cell+1;
            if (row > 0 && !open[x][z-2]) neighbors[count++] = cell-WIDTH;
            if (row+1 < HEIGHT && !open[x][z+2]) neighbors[count++] = cell+WIDTH;
            if (count == 0) { depth--; continue; }
            int next = neighbors[random.nextInt(count)];
            int nx = 2+(next%WIDTH)*2, nz = 6+(next/WIDTH)*2;
            open[(x+nx)/2][(z+nz)/2] = true;
            open[nx][nz] = true;
            stack[depth++] = next;
        }
        // 顶层两道梯口与下层两道梯口需要留足转身空间。
        for (int x = 14; x <= 16; x++) open[x][6] = open[x][7] = true;
        for (int x : new int[]{12,13,14,17,18}) open[x][18] = true;
    }

    boolean wall(int x, int z) {
        return x >= 2 && x <= 29 && z >= 6 && z <= 29 && !open[x][z];
    }
}
