package algo.select;

import algo.common.Metrics;

public final class DeterministicSelect {
    private static final int GROUP = 5;        // MoM5
    private static final int CUTOFF = 32;      // малые n решаем вставками

    private DeterministicSelect() {}

    /** Возвращает k-й (0-based) порядок из массива a (ИН-ПЛЕЙС, МУТИРУЕТ!). */
    public static int selectInPlace(int[] a, int k, Metrics m) {
        if (a == null || a.length == 0) throw new IllegalArgumentException("empty array");
        if (k < 0 || k >= a.length) throw new IllegalArgumentException("k out of range");
        if (m == null) m = new Metrics();
        m.startTimer();
        int ans = selectRec(a, 0, a.length, k, m);
        m.stopTimer();
        return ans;
    }

    /** Удобная обёртка: не мутирует исходный массив. */
    public static int select(int[] a, int k, Metrics m) {
        int[] copy = java.util.Arrays.copyOf(a, a.length);
        if (m != null) m.addAlloc(copy.length);
        return selectInPlace(copy, k, m);
    }

    private static int selectRec(int[] a, int lo, int hi, int k, Metrics m) {
        m.onEnter();
        int n = hi - lo;
        if (n <= CUTOFF) {
            insertionSort(a, lo, hi, m);
            int res = a[lo + k];
            m.onExit();
            return res;
        }

        // 1) Сортируем группы по 5 и вытаскиваем медианы в начало диапазона
        int groups = (n + GROUP - 1) / GROUP;
        for (int g = 0; g < groups; g++) {
            int gs = lo + g * GROUP;
            int ge = Math.min(gs + GROUP, hi);
            insertionSort(a, gs, ge, m);
            int medianIdx = gs + ((ge - gs) >> 1);
            swap(a, lo + g, medianIdx, m); // медиану в блок [lo .. lo+groups)
        }

        // 2) Рекурсивно берём медиану медиан как pivotValue
        int medianOfMedians = selectRec(a, lo, lo + groups, groups / 2, m);

        // 3) Трёхпутевое разбиение вокруг pivotValue → [ < ][ == ][ > ]
        int[] bounds = partition3(a, lo, hi, medianOfMedians, m);
        int ltEnd = bounds[0]; // последний индекс < pivot  => диапазон [lo .. ltEnd]
        int gtBeg = bounds[1]; // первый индекс > pivot     => диапазон [gtBeg .. hi)

        int leftSize = ltEnd - lo + 1;
        int midSize  = gtBeg - (ltEnd + 1);

        int res;
        if (k < leftSize) {
            res = selectRec(a, lo, ltEnd + 1, k, m);
        } else if (k < leftSize + midSize) {
            // принадлежит блоку равных — это и есть ответ
            res = medianOfMedians;
        } else {
            res = selectRec(a, gtBeg, hi, k - leftSize - midSize, m);
        }
        m.onExit();
        return res;
    }

    private static int[] partition3(int[] a, int lo, int hi, int pivot, Metrics m) {
        // Датч флаг: i — текущий, lt — конец блока <, gt — начало блока >
        int lt = lo, i = lo, gt = hi - 1;
        while (i <= gt) {
            m.comparisons++;
            if (a[i] < pivot) {
                swap(a, lt++, i++, m);
            } else {
                m.comparisons++;
                if (a[i] > pivot) {
                    swap(a, i, gt--, m);
                } else {
                    i++; // равно pivot
                }
            }
        }
        // Возврат: [lo..lt-1] < pivot, [lt..gt] == pivot, [gt+1..hi-1] > pivot
        return new int[]{lt - 1, gt + 1};
    }

    private static void insertionSort(int[] a, int lo, int hi, Metrics m) {
        for (int i = lo + 1; i < hi; i++) {
            int x = a[i];
            int j = i - 1;
            while (j >= lo) {
                m.comparisons++;
                if (a[j] <= x) break;
                a[j + 1] = a[j];
                m.swaps++;
                j--;
            }
            a[j + 1] = x;
        }
    }

    private static void swap(int[] a, int i, int j, Metrics m) {
        if (i == j) return;
        int t = a[i]; a[i] = a[j]; a[j] = t;
        if (m != null) m.swaps++;
    }

    // Демка
    public static void main(String[] args) {
        int[] a = {7,1,9,3,3,5,8,2,6,4};
        Metrics m = new Metrics();
        int k = 4; // 0-based
        int v = select(a, k, m);
        System.out.println("k=" + k + " -> " + v);
        System.out.println(m);
    }
}
