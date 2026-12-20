package net.esentialka.update;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.esentialka.Esentialka;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AutoUpdater {
    private static final String RELEASE_API =
            "https://api.github.com/repos/TinniHuMan/Esentilka/releases/latest";
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private AutoUpdater() {}

    public static void initialize() {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) {
            return;
        }

        Thread updater = new Thread(AutoUpdater::checkAndDownload, "Esentialka-Updater");
        updater.setDaemon(true);
        updater.start();
    }

    private static void checkAndDownload() {
        try {
            Path installedJar = getInstalledJar();
            if (installedJar == null) {
                Esentialka.LOGGER.info("Auto-update skipped: Esentialka is not loaded from a JAR in the mods folder.");
                return;
            }

            String currentVersion = FabricLoader.getInstance()
                    .getModContainer(Esentialka.MOD_ID)
                    .orElseThrow()
                    .getMetadata()
                    .getVersion()
                    .getFriendlyString();

            HttpResponse<String> releaseResponse = send(
                    HttpRequest.newBuilder(URI.create(RELEASE_API))
                            .header("Accept", "application/vnd.github+json")
                            .header("X-GitHub-Api-Version", "2022-11-28")
                            .header("User-Agent", "Esentialka-Mod-Updater")
                            .timeout(Duration.ofSeconds(20))
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );

            if (releaseResponse.statusCode() != 200) {
                Esentialka.LOGGER.warn("Could not check for updates. GitHub returned HTTP {}.", releaseResponse.statusCode());
                return;
            }

            JsonObject release = JsonParser.parseString(releaseResponse.body()).getAsJsonObject();
            String latestVersion = release.get("tag_name").getAsString().replaceFirst("^v", "");

            if (compareVersions(latestVersion, currentVersion) <= 0) {
                Esentialka.LOGGER.info("Esentialka is up to date ({}).", currentVersion);
                return;
            }

            JsonArray assets = release.getAsJsonArray("assets");
            String jarUrl = null;
            String checksumUrl = null;
            String jarName = null;

            for (int i = 0; i < assets.size(); i++) {
                JsonObject asset = assets.get(i).getAsJsonObject();
                String name = asset.get("name").getAsString();
                String url = asset.get("browser_download_url").getAsString();

                if (name.endsWith(".jar") && !name.endsWith("-sources.jar")) {
                    jarUrl = url;
                    jarName = name;
                } else if (name.endsWith(".jar.sha256")) {
                    checksumUrl = url;
                }
            }

            if (jarUrl == null || checksumUrl == null) {
                Esentialka.LOGGER.warn("A new Esentialka release exists, but its JAR or SHA-256 file is missing.");
                return;
            }

            HttpResponse<byte[]> jarResponse = send(
                    HttpRequest.newBuilder(URI.create(jarUrl))
                            .header("User-Agent", "Esentialka-Mod-Updater")
                            .timeout(Duration.ofMinutes(2))
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.ofByteArray()
            );

            HttpResponse<String> checksumResponse = send(
                    HttpRequest.newBuilder(URI.create(checksumUrl))
                            .header("User-Agent", "Esentialka-Mod-Updater")
                            .timeout(Duration.ofSeconds(20))
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );

            if (jarResponse.statusCode() != 200 || checksumResponse.statusCode() != 200) {
                Esentialka.LOGGER.warn("Could not download the Esentialka update.");
                return;
            }

            String expectedHash = checksumResponse.body().trim().split("\\s+")[0].toLowerCase();
            String actualHash = HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(jarResponse.body())
            );

            if (!actualHash.equals(expectedHash)) {
                Esentialka.LOGGER.error("Esentialka update failed SHA-256 verification. The file was not installed.");
                return;
            }

            Path downloadedJar = installedJar.resolveSibling(".esentialka-update-" + latestVersion + ".jar");
            Files.write(downloadedJar, jarResponse.body());

            if (scheduleWindowsInstall(installedJar, downloadedJar)) {
                Esentialka.LOGGER.info("Esentialka {} downloaded and verified. It will be installed automatically after Minecraft closes.", latestVersion);
            } else {
                Files.deleteIfExists(downloadedJar);
            }
        } catch (Exception exception) {
            Esentialka.LOGGER.warn("Esentialka auto-update check failed. The game will continue normally.", exception);
        }
    }

    private static Path getInstalledJar() {
        try {
            URI location = AutoUpdater.class.getProtectionDomain().getCodeSource().getLocation().toURI();
            Path jar = Path.of(location).toAbsolutePath().normalize();
            if (!Files.isRegularFile(jar) || !jar.getFileName().toString().endsWith(".jar")) {
                return null;
            }
            Path parent = jar.getParent();
            if (parent == null || parent.getFileName() == null
                    || !parent.getFileName().toString().equalsIgnoreCase("mods")) {
                return null;
            }
            return jar;
        } catch (Exception exception) {
            return null;
        }
    }

    private static boolean scheduleWindowsInstall(Path installedJar, Path downloadedJar) throws IOException {
        if (!System.getProperty("os.name", "").toLowerCase().contains("win")) {
            Esentialka.LOGGER.info("The update is downloaded, but automatic replacement is currently supported on Windows only.");
            return false;
        }

        Path script = installedJar.getParent().resolve(".esentialka-updater.ps1");
        long minecraftPid = ProcessHandle.current().pid();

        String powershell = """
                $ErrorActionPreference = 'Stop'
                $gamePid = %d
                $target = '%s'
                $download = '%s'
                while (Get-Process -Id $gamePid -ErrorAction SilentlyContinue) {
                    Start-Sleep -Seconds 2
                }
                try {
                    $backup = $target + '.bak'
                    Copy-Item -LiteralPath $target -Destination $backup -Force
                    Move-Item -LiteralPath $download -Destination $target -Force
                    Remove-Item -LiteralPath $backup -Force -ErrorAction SilentlyContinue
                } catch {
                    # Keep the downloaded file and backup for manual recovery if replacement fails.
                }
                """.formatted(minecraftPid, psQuote(installedJar), psQuote(downloadedJar));

        Files.writeString(script, powershell, StandardCharsets.UTF_8);

        new ProcessBuilder(
                "powershell.exe",
                "-NoProfile",
                "-WindowStyle", "Hidden",
                "-ExecutionPolicy", "Bypass",
                "-File", script.toString()
        ).redirectInput(ProcessBuilder.Redirect.DISCARD)
         .redirectOutput(ProcessBuilder.Redirect.DISCARD)
         .redirectError(ProcessBuilder.Redirect.DISCARD)
         .start();

        return true;
    }

    private static String psQuote(Path path) {
        return path.toAbsolutePath().normalize().toString().replace("'", "''");
    }

    private static int compareVersions(String left, String right) {
        int[] a = versionParts(left);
        int[] b = versionParts(right);
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int av = i < a.length ? a[i] : 0;
            int bv = i < b.length ? b[i] : 0;
            if (av != bv) return Integer.compare(av, bv);
        }
        return 0;
    }

    private static int[] versionParts(String version) {
        Matcher matcher = Pattern.compile("^v?([0-9]+(?:\\.[0-9]+)*)").matcher(version);
        if (!matcher.find()) return new int[]{0};
        String[] parts = matcher.group(1).split("\\.");
        int[] result = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            result[i] = Integer.parseInt(parts[i]);
        }
        return result;
    }

    private static <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler)
            throws IOException, InterruptedException {
        return HTTP.send(request, handler);
    }
}
