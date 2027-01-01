package com.zetaplugins.lifestealz.plugin.command.admin;

import com.zetaplugins.lifestealz.plugin.LifeStealZ;
import com.zetaplugins.lifestealz.plugin.command.CommandSupport;
import com.zetaplugins.lifestealz.plugin.command.Permissions;
import com.zetaplugins.zetacore.command.ArgumentList;
import com.zetaplugins.zetacore.command.CommandContext;
import com.zetaplugins.zetacore.command.exception.CommandException;
import com.zetaplugins.zetacore.command.exception.CommandUsageException;
import com.zetaplugins.zetacore.config.ConfigService;
import com.zetaplugins.zetacore.debug.ReportDataCollector;
import com.zetaplugins.zetacore.debug.ReportFileWriter;
import com.zetaplugins.zetacore.debug.data.DebugReport;
import com.zetaplugins.zetacore.debug.uploader.ZetaDebugReportUploader;
import com.zetaplugins.zetacore.di.annotation.Service;
import com.zetaplugins.zetacore.permission.Permission;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/** Collects versions, plugins, logs and configs for support, as files or as a link to share. */
@Service
final class DebugSubCommand implements SubCommand {
    private static final String USAGE = "/lifestealz debug <upload | generate>";
    private static final String MODRINTH_ID = "l8Uv7FzS";
    private static final String REDACTED = "REDACTED";

    private final LifeStealZ plugin;
    private final CommandSupport support;
    private final ConfigService configs;

    DebugSubCommand(LifeStealZ plugin, CommandSupport support, ConfigService configs) {
        this.plugin = plugin;
        this.support = support;
        this.configs = configs;
    }

    @Override
    public String name() {
        return "debug";
    }

    @Override
    public Permission permission() {
        return Permissions.DEBUG;
    }

    @Override
    public void execute(CommandContext ctx) throws CommandException {
        ArgumentList args = ctx.getArgs();
        switch (args.getString(1, "").toLowerCase(Locale.ROOT)) {
            case "upload" -> {
                if ("confirm".equalsIgnoreCase(args.getString(2, ""))) upload(ctx.getSender());
                else support.messages().send(ctx.getSender(), "debugUploadConfirm",
                        Map.of("%command%", "/lifestealz debug upload confirm"));
            }
            case "generate" -> generate(ctx.getSender());
            default -> throw new CommandUsageException(USAGE);
        }
    }

    private void upload(CommandSender sender) {
        support.messages().send(sender, "generatingDebugReport", Map.of());
        support.whenDone(sender, withReport(report -> ZetaDebugReportUploader.uploadReport(report, plugin)),
                "debugFailedUpload", url -> {
                    // The uploader has already logged why it failed.
                    if (url == null) support.messages().send(sender, "debugFailedUpload", Map.of());
                    else support.messages().send(sender, "debugUploadSuccess", Map.of("%url%", url));
                });
    }

    private void generate(CommandSender sender) {
        File json = new File("debug-report.json");
        File text = new File("debug-report.txt");
        support.messages().send(sender, "generatingDebugReport", Map.of());
        support.whenDone(sender, withReport(report -> {
            try {
                ReportFileWriter.writeJsonReportToFile(report, json);
                ReportFileWriter.writeTextReportToFile(report, text);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return report;
        }), "errorWhileGeneratingDebugReport", report -> support.messages().send(sender, "debugFileCreated",
                Map.of("%jsonPath%", json.getAbsolutePath(), "%txtPath%", text.getAbsolutePath())));
    }

    /** Collects a report and passes it to the action, both off the server thread. */
    private <T> CompletableFuture<T> withReport(Function<DebugReport, T> action) {
        File pluginFile = plugin.getPluginFile();
        Map<String, String> files = Map.of(
                "config.yml", redacted(configs.getConfig("config"), "webhook.url"),
                "storage.yml", redacted(configs.getConfig("storage"), "host", "username", "password"),
                "items.yml", redacted(configs.getConfig("items")));
        return CompletableFuture.supplyAsync(
                () -> action.apply(ReportDataCollector.collect(MODRINTH_ID, plugin, pluginFile, files)),
                task -> Bukkit.getScheduler().runTaskAsynchronously(plugin, task));
    }

    /** The config as text, without the values that must not be shared. Empty values stay visible as such. */
    static String redacted(FileConfiguration config, String... secretPaths) {
        YamlConfiguration copy = new YamlConfiguration();
        try {
            copy.loadFromString(config.saveToString());
        } catch (InvalidConfigurationException e) {
            throw new IllegalStateException("Could not copy a config", e);
        }
        for (String path : secretPaths) {
            Object value = copy.get(path);
            if (value != null && !value.toString().isBlank()) copy.set(path, REDACTED);
        }
        return copy.saveToString();
    }

    @Override
    public List<String> complete(CommandContext ctx) {
        return ctx.getArgs().size() == 2 ? List.of("upload", "generate") : List.of();
    }
}
