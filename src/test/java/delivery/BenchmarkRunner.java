package delivery;

public final class BenchmarkRunner {
    private static final long TRIAL_LIMIT_MS = 2000L;
    private static final long LCG_MULTIPLIER = 6364136223846793005L;
    private static final long LCG_INCREMENT = 1442695040888963407L;

    private static long seed;
    private static Object retainedStructure;
    private static Object retainedResult;
    private static long retainedChecksum;

    private static final class Result {
        final double medianMs;
        final double medianHeapDeltaBytes;
        final long checksum;
        final int trials;
        final boolean singleTrial;
        final int auxiliaryCount;

        Result(double medianMs, double medianHeapDeltaBytes, long checksum, int trials,
                boolean singleTrial, int auxiliaryCount) {
            this.medianMs = medianMs;
            this.medianHeapDeltaBytes = medianHeapDeltaBytes;
            this.checksum = checksum;
            this.trials = trials;
            this.singleTrial = singleTrial;
            this.auxiliaryCount = auxiliaryCount;
        }
    }

    private BenchmarkRunner() {
    }

    public static void main(String[] args) {
        printEnvironment();
        warmup();
        printRoutingBenchmarks();
        printPrioritizationBenchmarks();
        printStateTrackingBenchmarks();
        System.out.println("Benchmark complete.");
    }

    private static void printEnvironment() {
        System.out.println("=== Reproduction ===");
        System.out.println("mvn test-compile");
        System.out.println("java -cp \"target/classes;target/test-classes\" delivery.BenchmarkRunner");
        System.out.println();
        System.out.println("=== Environment ===");
        System.out.println("OS: " + System.getProperty("os.name") + " " + System.getProperty("os.version"));
        String cpu = System.getenv("PROCESSOR_IDENTIFIER");
        if (cpu == null || cpu.length() == 0) {
            cpu = "not available";
        }
        System.out.println("CPU identifier: " + cpu);
        System.out.println("CPU architecture: " + System.getProperty("os.arch")
                + "; logical processors: " + Runtime.getRuntime().availableProcessors());
        System.out.println("Java version: " + System.getProperty("java.version"));
        System.out.println("Runtime version: " + System.getProperty("java.runtime.version"));
        System.out.println("JVM: " + System.getProperty("java.vm.name")
                + " " + System.getProperty("java.vm.version"));
        System.out.println("Heap initial bytes: " + Runtime.getRuntime().totalMemory());
        System.out.println("Heap max bytes: " + Runtime.getRuntime().maxMemory());
        System.out.println("Heap notes: delta = totalMemory()-freeMemory() after best-effort System.gc() + 50 ms; approximate, retained structures stay reachable until measured.");
        System.out.println("Layout note: BenchmarkRunner.java lives in src/test/java/delivery/ by Maven convention for test-only helpers; it has no @Test methods.");
        System.out.println("Timing note: median ms over 3 trials; single trial only when the first trial exceeds 2000 ms.");
        System.out.println("Speedup = baseline / custom; values above 1.00 mean the custom structure or algorithm is faster.");
    }

    private static void warmup() {
        WeightedGraph graph = buildSparseGraph(64);
        DijkstraResult heapResult = Dijkstra.shortestPathsHeap(graph, 0);
        DijkstraResult scanResult = Dijkstra.shortestPathsArrayScan(graph, 0);
        long checksum = dijkstraChecksum(heapResult) ^ dijkstraChecksum(scanResult);

        Order[] orders = createOrders(256);
        OrderMinHeap orderHeap = new OrderMinHeap();
        Order[] extractedOrders = new Order[orders.length];
        for (int i = 0; i < orders.length; i++) {
            orderHeap.insert(orders[i]);
        }
        for (int i = 0; i < extractedOrders.length; i++) {
            extractedOrders[i] = orderHeap.extractMin();
        }
        checksum ^= orderChecksum(extractedOrders);

        Rider[] riders = createRiders(256);
        RiderTable riderTable = new RiderTable();
        Rider[] foundRiders = new Rider[riders.length];
        for (int i = 0; i < riders.length; i++) {
            riderTable.put(riders[i].id(), riders[i]);
        }
        for (int i = 0; i < foundRiders.length; i++) {
            foundRiders[i] = riderTable.get(riders[riders.length - 1 - i].id());
        }
        checksum ^= riderChecksum(foundRiders);

        retainedStructure = graph;
        retainedResult = orderHeap;
        retainedChecksum = checksum;
        System.out.println("Warmup complete (excluded from reported timings). checksum=" + retainedChecksum);
        clearRetained();
    }

    private static void printRoutingBenchmarks() {
        System.out.println();
        System.out.println("=== Routing Benchmark (N = V nodes, source = 0; median ms and median heap delta) ===");
        System.out.println("Custom = Dijkstra.shortestPathsHeap; baseline = Dijkstra.shortestPathsArrayScan.");
        System.out.println("Graph       V       E     Heap ms   Scan ms   Speedup   Heap KiB   Scan KiB   Trials heap/scan   Heap checksum          Scan checksum          Match");
        int[] sparseSizes = {500, 2000, 5000, 10000, 20000};
        for (int i = 0; i < sparseSizes.length; i++) {
            printRoutingRow("sparse", sparseSizes[i], false);
        }
        int[] denseSizes = {200, 500, 1000};
        for (int i = 0; i < denseSizes.length; i++) {
            printRoutingRow("dense", denseSizes[i], true);
        }
    }

    private static void printRoutingRow(String kind, int nodes, boolean dense) {
        Result heap = measureRouting(nodes, dense, true);
        Result scan = measureRouting(nodes, dense, false);
        System.out.println(pad(kind, 10)
                + pad(String.valueOf(nodes), 7)
                + pad(String.valueOf(heap.auxiliaryCount), 8)
                + pad(fmt(heap.medianMs), 10)
                + pad(fmt(scan.medianMs), 10)
                + pad(fmt(speedup(scan.medianMs, heap.medianMs)), 10)
                + pad(fmt(heap.medianHeapDeltaBytes / 1024.0), 11)
                + pad(fmt(scan.medianHeapDeltaBytes / 1024.0), 11)
                + pad(trialText(heap) + "/" + trialText(scan), 19)
                + pad(String.valueOf(heap.checksum), 22)
                + pad(String.valueOf(scan.checksum), 22)
                + match(heap.checksum, scan.checksum));
    }

    private static void printPrioritizationBenchmarks() {
        System.out.println();
        System.out.println("=== Prioritization Benchmark (N = order requests; insert N then extract N; median ms and median heap delta) ===");
        System.out.println("Custom = OrderMinHeap; baseline = unsorted Order[] with linear min scan.");
        System.out.println("N        Heap ms   Array ms   Speedup   Heap KiB   Array KiB   Trials heap/array   Heap checksum          Array checksum          Match");
        int[] sizes = {1000, 5000, 10000, 20000};
        for (int i = 0; i < sizes.length; i++) {
            Result heap = measurePrioritization(sizes[i], true);
            Result array = measurePrioritization(sizes[i], false);
            System.out.println(pad(String.valueOf(sizes[i]), 9)
                    + pad(fmt(heap.medianMs), 10)
                    + pad(fmt(array.medianMs), 11)
                    + pad(fmt(speedup(array.medianMs, heap.medianMs)), 10)
                    + pad(fmt(heap.medianHeapDeltaBytes / 1024.0), 11)
                    + pad(fmt(array.medianHeapDeltaBytes / 1024.0), 12)
                    + pad(trialText(heap) + "/" + trialText(array), 20)
                    + pad(String.valueOf(heap.checksum), 22)
                    + pad(String.valueOf(array.checksum), 23)
                    + match(heap.checksum, array.checksum));
        }
    }

    private static void printStateTrackingBenchmarks() {
        System.out.println();
        System.out.println("=== State Tracking Benchmark (N = riders; insert N then look up N; median ms and median heap delta) ===");
        System.out.println("Custom = RiderTable; baseline = unsorted Rider[] with linear lookup.");
        System.out.println("N        Table ms   Array ms   Speedup   Table KiB   Array KiB   Trials table/array   Table checksum         Array checksum         Match");
        int[] sizes = {1000, 5000, 10000, 20000};
        for (int i = 0; i < sizes.length; i++) {
            Result table = measureTracking(sizes[i], true);
            Result array = measureTracking(sizes[i], false);
            System.out.println(pad(String.valueOf(sizes[i]), 9)
                    + pad(fmt(table.medianMs), 11)
                    + pad(fmt(array.medianMs), 11)
                    + pad(fmt(speedup(array.medianMs, table.medianMs)), 10)
                    + pad(fmt(table.medianHeapDeltaBytes / 1024.0), 12)
                    + pad(fmt(array.medianHeapDeltaBytes / 1024.0), 12)
                    + pad(trialText(table) + "/" + trialText(array), 21)
                    + pad(String.valueOf(table.checksum), 23)
                    + pad(String.valueOf(array.checksum), 23)
                    + match(table.checksum, array.checksum));
        }
    }

    private static Result measureRouting(int nodes, boolean dense, boolean useHeap) {
        double[] times = new double[3];
        double[] deltas = new double[3];
        long checksum = 0L;
        int edges = 0;
        int trials = 0;
        boolean singleTrial = false;

        for (int trial = 0; trial < 3; trial++) {
            long before = usedHeap();
            WeightedGraph graph = dense ? buildDenseGraph(nodes) : buildSparseGraph(nodes);
            edges = graph.edgeCount();

            long start = System.nanoTime();
            DijkstraResult result;
            if (useHeap) {
                result = Dijkstra.shortestPathsHeap(graph, 0);
            } else {
                result = Dijkstra.shortestPathsArrayScan(graph, 0);
            }
            long elapsed = System.nanoTime() - start;

            checksum = dijkstraChecksum(result);
            retainedStructure = graph;
            retainedResult = result;
            retainedChecksum = checksum;
            long after = usedHeap();

            times[trial] = toMs(elapsed);
            deltas[trial] = (double) (after - before);
            trials = trial + 1;
            clearRetained();

            if (times[trial] > TRIAL_LIMIT_MS) {
                singleTrial = true;
                break;
            }
        }

        sortAscending(times, trials);
        sortAscending(deltas, trials);
        return new Result(median(times, trials), median(deltas, trials), checksum, trials, singleTrial, edges);
    }

    private static Result measurePrioritization(int count, boolean useHeap) {
        double[] times = new double[3];
        double[] deltas = new double[3];
        long checksum = 0L;
        int trials = 0;
        boolean singleTrial = false;

        for (int trial = 0; trial < 3; trial++) {
            long before = usedHeap();
            Order[] source = createOrders(count);
            OrderMinHeap heap = null;
            Order[] baseline = null;
            Order[] extracted = new Order[count];

            long start = System.nanoTime();
            if (useHeap) {
                heap = new OrderMinHeap();
                for (int i = 0; i < count; i++) {
                    heap.insert(source[i]);
                }
                for (int i = 0; i < count; i++) {
                    extracted[i] = heap.extractMin();
                }
            } else {
                baseline = new Order[count];
                for (int i = 0; i < count; i++) {
                    baseline[i] = source[i];
                }
                int remaining = count;
                for (int i = 0; i < count; i++) {
                    int best = findMinIndex(baseline, remaining);
                    extracted[i] = baseline[best];
                    baseline[best] = baseline[remaining - 1];
                    baseline[remaining - 1] = null;
                    remaining--;
                }
            }
            long elapsed = System.nanoTime() - start;

            checksum = orderChecksum(extracted);
            retainedStructure = useHeap ? heap : baseline;
            retainedResult = extracted;
            retainedChecksum = checksum;
            long after = usedHeap();

            times[trial] = toMs(elapsed);
            deltas[trial] = (double) (after - before);
            trials = trial + 1;
            clearRetained();

            if (times[trial] > TRIAL_LIMIT_MS) {
                singleTrial = true;
                break;
            }
        }

        sortAscending(times, trials);
        sortAscending(deltas, trials);
        return new Result(median(times, trials), median(deltas, trials), checksum, trials, singleTrial, count);
    }

    private static Result measureTracking(int count, boolean useTable) {
        double[] times = new double[3];
        double[] deltas = new double[3];
        long checksum = 0L;
        int trials = 0;
        boolean singleTrial = false;

        for (int trial = 0; trial < 3; trial++) {
            long before = usedHeap();
            Rider[] source = createRiders(count);
            RiderTable table = null;
            Rider[] baseline = null;
            Rider[] found = new Rider[count];

            long start = System.nanoTime();
            if (useTable) {
                table = new RiderTable();
                for (int i = 0; i < count; i++) {
                    table.put(source[i].id(), source[i]);
                }
                for (int i = 0; i < count; i++) {
                    found[i] = table.get(source[count - 1 - i].id());
                }
            } else {
                baseline = new Rider[count];
                for (int i = 0; i < count; i++) {
                    baseline[i] = source[i];
                }
                for (int i = 0; i < count; i++) {
                    found[i] = linearLookup(baseline, source[count - 1 - i].id(), count);
                }
            }
            long elapsed = System.nanoTime() - start;

            checksum = riderChecksum(found);
            retainedStructure = useTable ? table : baseline;
            retainedResult = found;
            retainedChecksum = checksum;
            long after = usedHeap();

            times[trial] = toMs(elapsed);
            deltas[trial] = (double) (after - before);
            trials = trial + 1;
            clearRetained();

            if (times[trial] > TRIAL_LIMIT_MS) {
                singleTrial = true;
                break;
            }
        }

        sortAscending(times, trials);
        sortAscending(deltas, trials);
        return new Result(median(times, trials), median(deltas, trials), checksum, trials, singleTrial, count);
    }

    private static WeightedGraph buildSparseGraph(int nodes) {
        seed = 0x9E3779B97F4A7C15L ^ nodes;
        WeightedGraph graph = new WeightedGraph(nodes);
        int[] offsets = {1, 7, 31, 97};
        for (int from = 0; from < nodes; from++) {
            for (int i = 0; i < offsets.length; i++) {
                int to = (from + offsets[i]) % nodes;
                if (to != from) {
                    graph.addEdge(from, to, nextWeight());
                }
            }
        }
        return graph;
    }

    private static WeightedGraph buildDenseGraph(int nodes) {
        seed = 0xD1B54A32D192ED03L ^ nodes;
        WeightedGraph graph = new WeightedGraph(nodes);
        for (int from = 0; from < nodes; from++) {
            for (int to = 0; to < nodes; to++) {
                if (from != to && ((from + to) % 4) == 0) {
                    graph.addEdge(from, to, nextWeight());
                }
            }
        }
        return graph;
    }

    private static Order[] createOrders(int count) {
        seed = 0x94D049BB133111EBL ^ count;
        Order[] orders = new Order[count];
        for (int i = 0; i < count; i++) {
            int id = i + 1;
            int pickupNode = i % 1000;
            int dropOffNode = (i * 37 + 11) % 1000;
            long deadline = nextInt(1000);
            orders[i] = new Order(id, pickupNode, dropOffNode, deadline, i);
        }
        return orders;
    }

    private static Rider[] createRiders(int count) {
        seed = 0xBF58476D1CE4E5B9L ^ count;
        Rider[] riders = new Rider[count];
        for (int i = 0; i < count; i++) {
            riders[i] = new Rider(i + 1, nextInt(1000));
        }
        return riders;
    }

    private static Rider linearLookup(Rider[] riders, int key, int count) {
        for (int i = 0; i < count; i++) {
            if (riders[i].id() == key) {
                return riders[i];
            }
        }
        return null;
    }

    private static int findMinIndex(Order[] orders, int count) {
        int best = 0;
        for (int i = 1; i < count; i++) {
            if (comesBefore(orders[i], orders[best])) {
                best = i;
            }
        }
        return best;
    }

    private static boolean comesBefore(Order left, Order right) {
        int byDeadline = Long.compare(left.deadline(), right.deadline());
        if (byDeadline != 0) {
            return byDeadline < 0;
        }
        return Long.compare(left.arrivalOrder(), right.arrivalOrder()) < 0;
    }

    private static long dijkstraChecksum(DijkstraResult result) {
        long checksum = 31L * result.source() + result.nodeCount();
        for (int i = 0; i < result.nodeCount(); i++) {
            long value = 0L;
            if (result.reachable(i)) {
                value = result.distanceTo(i) % 1000003L;
            }
            checksum = 31L * checksum + value;
        }
        return checksum;
    }

    private static long orderChecksum(Order[] orders) {
        long checksum = 17L;
        for (int i = 0; i < orders.length; i++) {
            if (orders[i] == null) {
                throw new IllegalStateException("Missing extracted order.");
            }
            checksum = 31L * checksum + orders[i].id();
            checksum = 31L * checksum + (orders[i].deadline() % 1000003L);
            checksum = 31L * checksum + orders[i].arrivalOrder();
        }
        return checksum;
    }

    private static long riderChecksum(Rider[] riders) {
        long checksum = 19L;
        for (int i = 0; i < riders.length; i++) {
            if (riders[i] == null) {
                throw new IllegalStateException("Missing looked-up rider.");
            }
            checksum = 31L * checksum + riders[i].id();
            checksum = 31L * checksum + riders[i].location();
        }
        return checksum;
    }

    private static long usedHeap() {
        System.gc();
        try {
            Thread.sleep(50);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
        Runtime runtime = Runtime.getRuntime();
        return runtime.totalMemory() - runtime.freeMemory();
    }

    private static void clearRetained() {
        retainedStructure = null;
        retainedResult = null;
        retainedChecksum = 0L;
    }

    private static long nextRandom() {
        seed = seed * LCG_MULTIPLIER + LCG_INCREMENT;
        return seed >>> 1;
    }

    private static int nextInt(int bound) {
        return (int) (nextRandom() % bound);
    }

    private static int nextWeight() {
        return nextInt(100) + 1;
    }

    private static double toMs(long nanoseconds) {
        return nanoseconds / 1000000.0;
    }

    private static double speedup(double baselineMs, double customMs) {
        if (customMs <= 0.0) {
            return 0.0;
        }
        return baselineMs / customMs;
    }

    private static double median(double[] values, int count) {
        if ((count & 1) == 1) {
            return values[count / 2];
        }
        return (values[count / 2 - 1] + values[count / 2]) / 2.0;
    }

    private static void sortAscending(double[] values, int count) {
        for (int i = 0; i < count; i++) {
            for (int j = i + 1; j < count; j++) {
                if (values[i] > values[j]) {
                    double temp = values[i];
                    values[i] = values[j];
                    values[j] = temp;
                }
            }
        }
    }

    private static String fmt(double value) {
        return String.valueOf(Math.round(value * 100.0) / 100.0);
    }

    private static String trialText(Result result) {
        if (result.singleTrial) {
            return result.trials + "(>2s)";
        }
        return String.valueOf(result.trials);
    }

    private static String match(long custom, long baseline) {
        if (custom == baseline) {
            return "MATCH";
        }
        return "MISMATCH";
    }

    private static String pad(String value, int width) {
        StringBuilder builder = new StringBuilder(value);
        while (builder.length() < width) {
            builder.append(' ');
        }
        return builder.toString();
    }
}
