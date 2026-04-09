package com.sparta;

import java.util.Random;

public class Main {
    // === 시뮬레이션 설정 ===
    private static final int WIDTH = 6;                                    // 세로줄 수
    private static final int TRIALS = 200_000;                             // 가로줄 개수별 시뮬레이션 횟수
    private static final int[] RUNG_COUNTS = {                             // 가로줄 개수 (변수)
            1, 2, 3, 4, 5, 6, 7, 8, 9, 10,
            12, 15, 20, 30, 50, 100, 300
    };

    static void main() {
        IO.println("=== 사다리타기 시뮬레이션 ===");
        IO.println("세로줄 수: " + WIDTH);
        IO.println("시뮬레이션 횟수: " + TRIALS + "회 / 가로줄 개수");
        IO.println(String.format("균등 분포 기대값(참고): %.2f%%", 100.0 / WIDTH));
        IO.println("");

        // counts[k][start][end] = RUNG_COUNTS[k]개 가로줄에서 start→end 도착 횟수
        int[][][] counts = simulateTransitionMatrix();

        // 당첨 자리가 1번 ~ 6번으로 고정된 6가지 케이스
        for (int winner = 0; winner < WIDTH; winner++) {
            printFixedWinnerTable(counts, winner);
        }

        // 당첨 자리가 매 시도마다 균등 무작위로 결정되는 케이스
        printRandomWinnerTable();

        // 사람의 편향: 당첨 자리를 양 끝에 더 자주 배치하는 경향
        double[] edgeBias = {0.30, 0.10, 0.10, 0.10, 0.10, 0.30};
        printWeightedWinnerTable(counts, edgeBias,
                "당첨이 양 끝 편향 (1·6번 30%, 2~5번 10%)");

        // 비교용: 당첨 자리가 가운데에 더 자주 배치되는 경우
        double[] middleBias = {0.10, 0.10, 0.30, 0.30, 0.10, 0.10};
        printWeightedWinnerTable(counts, middleBias,
                "당첨이 가운데 편향 (3·4번 30%, 1·2·5·6번 10%)");
    }

    /** 가로줄 개수마다 6×6 도착 횟수 행렬을 시뮬레이션해서 반환. */
    private static int[][][] simulateTransitionMatrix() {
        int[][][] counts = new int[RUNG_COUNTS.length][WIDTH][WIDTH];
        for (int k = 0; k < RUNG_COUNTS.length; k++) {
            int rungCount = RUNG_COUNTS[k];
            Random random = new Random(20260409L + rungCount);
            int[] rungCols = new int[rungCount];
            for (int t = 0; t < TRIALS; t++) {
                buildRandomLadder(rungCols, random);
                for (int start = 0; start < WIDTH; start++) {
                    int end = traceLadder(rungCols, start);
                    counts[k][start][end]++;
                }
            }
        }
        return counts;
    }

    private static void printFixedWinnerTable(int[][][] counts, int winner) {
        IO.println("=== 당첨 자리 = " + (winner + 1) + "번 ===");
        printTableHeader();
        for (int k = 0; k < RUNG_COUNTS.length; k++) {
            int[] row = new int[WIDTH];
            for (int s = 0; s < WIDTH; s++) {
                row[s] = counts[k][s][winner];
            }
            printTableRow(RUNG_COUNTS[k], row);
        }
        printTableFooter();
        IO.println("");
    }

    private static void printRandomWinnerTable() {
        IO.println("=== 당첨 자리 = 매 시도마다 무작위 ===");
        printTableHeader();
        for (int rungCount : RUNG_COUNTS) {
            int[] wins = new int[WIDTH];
            Random random = new Random(20260410L + rungCount);
            int[] rungCols = new int[rungCount];
            for (int t = 0; t < TRIALS; t++) {
                buildRandomLadder(rungCols, random);
                int winner = random.nextInt(WIDTH);
                for (int start = 0; start < WIDTH; start++) {
                    int end = traceLadder(rungCols, start);
                    if (end == winner) {
                        wins[start]++;
                    }
                }
            }
            printTableRow(rungCount, wins);
        }
        printTableFooter();
        IO.println("");
    }

    /**
     * 당첨 자리가 주어진 가중치 분포를 따를 때 각 시작 자리의 당첨 확률을 출력.
     * 캐시된 도착 횟수 행렬에서 가중 평균으로 계산하므로 별도 시뮬레이션 불필요.
     */
    private static void printWeightedWinnerTable(int[][][] counts, double[] weights, String label) {
        IO.println("=== " + label + " ===");
        printTableHeader();
        for (int k = 0; k < RUNG_COUNTS.length; k++) {
            double[] pcts = new double[WIDTH];
            for (int s = 0; s < WIDTH; s++) {
                double prob = 0;
                for (int e = 0; e < WIDTH; e++) {
                    prob += weights[e] * counts[k][s][e] / (double) TRIALS;
                }
                pcts[s] = prob * 100.0;
            }
            printTableRowPct(RUNG_COUNTS[k], pcts);
        }
        printTableFooter();
        IO.println("");
    }

    private static void printTableRowPct(int rungCount, double[] pcts) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("│ %11d │", rungCount));
        double total = 0;
        for (int s = 0; s < WIDTH; s++) {
            sb.append(String.format(" %5.2f%% │", pcts[s]));
            total += pcts[s];
        }
        sb.append(String.format(" %6.2f%% │", total));
        IO.println(sb.toString());
    }

    private static void printTableHeader() {
        IO.println("┌─────────────┬────────┬────────┬────────┬────────┬────────┬────────┬─────────┐");
        IO.println("│ 가로줄/자리    │  1번   │  2번    │  3번   │  4번    │  5번   │  6번    │  합계    │");
        IO.println("├─────────────┼────────┼────────┼────────┼────────┼────────┼────────┼─────────┤");
    }

    private static void printTableRow(int rungCount, int[] counts) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("│ %11d │", rungCount));
        double total = 0;
        for (int s = 0; s < WIDTH; s++) {
            double pct = counts[s] * 100.0 / TRIALS;
            sb.append(String.format(" %5.2f%% │", pct));
            total += pct;
        }
        sb.append(String.format(" %6.2f%% │", total));
        IO.println(sb.toString());
    }

    private static void printTableFooter() {
        IO.println("└─────────────┴────────┴────────┴────────┴────────┴────────┴────────┴─────────┘");
    }

    /** rungCols.length 개 가로줄을 무작위 위치(세로줄 col과 col+1 사이)에 배치. */
    private static void buildRandomLadder(int[] rungCols, Random random) {
        for (int i = 0; i < rungCols.length; i++) {
            rungCols[i] = random.nextInt(WIDTH - 1);
        }
    }

    /** start 위치에서 출발해 모든 가로줄을 통과한 후 도착 위치(0-based)를 반환. */
    private static int traceLadder(int[] rungCols, int start) {
        int pos = start;
        for (int col : rungCols) {
            if (pos == col) {
                pos++;
            } else if (pos == col + 1) {
                pos--;
            }
        }
        return pos;
    }
}
