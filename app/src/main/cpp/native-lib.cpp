#include <jni.h>
#include <cstring>
#include <vector>
#include <cstdint>

// ---------------------------------------------------------------------------
// Conway's Game of Life  — next-generation kernel
//
// Rules:
//   1. A live cell with 2 or 3 live neighbours survives.
//   2. A dead cell with exactly 3 live neighbours becomes alive.
//   3. All other cells die / stay dead.
// ---------------------------------------------------------------------------

static inline int idx(int row, int col, int cols) {
    return row * cols + col;
}

extern "C" JNIEXPORT void JNICALL
Java_com_cellularautomata_CellularAutomataView_nextGeneration(
        JNIEnv* env,
        jobject,
        jbyteArray currentGrid,
        jbyteArray nextGrid,
        jint rows,
        jint cols) {

    jbyte* cur  = env->GetByteArrayElements(currentGrid, nullptr);
    jbyte* next = env->GetByteArrayElements(nextGrid,    nullptr);

    for (int r = 0; r < rows; ++r) {
        for (int c = 0; c < cols; ++c) {
            int neighbours = 0;
            for (int dr = -1; dr <= 1; ++dr) {
                for (int dc = -1; dc <= 1; ++dc) {
                    if (dr == 0 && dc == 0) continue;
                    int nr = r + dr;
                    int nc = c + dc;
                    // Wrap around (toroidal grid)
                    if (nr < 0)    nr += rows;
                    if (nr >= rows) nr -= rows;
                    if (nc < 0)    nc += cols;
                    if (nc >= cols) nc -= cols;
                    if (cur[idx(nr, nc, cols)] != 0) ++neighbours;
                }
            }
            jbyte alive = cur[idx(r, c, cols)];
            if (alive) {
                next[idx(r, c, cols)] = (neighbours == 2 || neighbours == 3) ? 1 : 0;
            } else {
                next[idx(r, c, cols)] = (neighbours == 3) ? 1 : 0;
            }
        }
    }

    env->ReleaseByteArrayElements(currentGrid, cur,  JNI_ABORT);
    env->ReleaseByteArrayElements(nextGrid,    next, 0);
}

extern "C" JNIEXPORT void JNICALL
Java_com_cellularautomata_CellularAutomataView_randomise(
        JNIEnv* env,
        jobject /* this */,
        jbyteArray grid,
        jint size,
        jint seed) {

    jbyte* cells = env->GetByteArrayElements(grid, nullptr);
    // Simple LCG random for speed
    uint32_t state = (uint32_t)seed;
    for (int i = 0; i < size; ++i) {
        state = state * 1664525u + 1013904223u;
        cells[i] = (state >> 31) & 1;   // top bit — roughly 50 % density
    }
    env->ReleaseByteArrayElements(grid, cells, 0);
}