package shuffleguard.experiments;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;

// Writes results/phase00_setup/env_report.json with JVM / OS / hardware info
// and a network reachability check.  Run via:
//   mvnw.cmd compile exec:java -Dexec.mainClass="shuffleguard.experiments.EnvReport"
public class EnvReport {

    public static void main(String[] args) throws IOException {
        Runtime rt = Runtime.getRuntime();

        String gitHash = gitShortHash();
        boolean network = checkNetwork("https://repo.maven.apache.org");

        // Build JSON by hand — no external library needed.
        String json = "{\n"
                + "  \"timestamp\":       \"" + Instant.now() + "\",\n"
                + "  \"git_hash\":        \"" + gitHash + "\",\n"
                + "  \"java_version\":    \"" + System.getProperty("java.version") + "\",\n"
                + "  \"java_vendor\":     \"" + System.getProperty("java.vendor") + "\",\n"
                + "  \"os_name\":         \"" + System.getProperty("os.name") + "\",\n"
                + "  \"os_version\":      \"" + System.getProperty("os.version") + "\",\n"
                + "  \"os_arch\":         \"" + System.getProperty("os.arch") + "\",\n"
                + "  \"cpu_cores\":       " + rt.availableProcessors() + ",\n"
                + "  \"max_heap_mb\":     " + (rt.maxMemory() / 1_048_576L) + ",\n"
                + "  \"network_access\":  " + network + "\n"
                + "}\n";

        Path out = Paths.get("results", "phase00_setup", "env_report.json");
        Files.createDirectories(out.getParent());
        Files.writeString(out, json);

        System.out.println("[EnvReport] Written: " + out.toAbsolutePath());
        System.out.print(json);
    }

    // Attempt a HEAD request; return true if the server responds (any HTTP status).
    static boolean checkNetwork(String urlStr) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setRequestMethod("HEAD");
            conn.setConnectTimeout(4_000);
            conn.setReadTimeout(4_000);
            conn.connect();
            int code = conn.getResponseCode();
            conn.disconnect();
            return code > 0;
        } catch (Exception e) {
            return false;
        }
    }

    // Ask git for the short hash of HEAD; returns "unknown" if git is not available.
    static String gitShortHash() {
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"git", "rev-parse", "--short", "HEAD"});
            String out = new String(p.getInputStream().readAllBytes()).trim();
            return out.isEmpty() ? "unknown" : out;
        } catch (Exception e) {
            return "unknown";
        }
    }
}
