package com.zetaplugins.lifestealz.plugin.command.admin;

import com.zetaplugins.lifestealz.plugin.StorageService;
import com.zetaplugins.lifestealz.plugin.command.CommandSupport;
import com.zetaplugins.lifestealz.plugin.command.Permissions;
import com.zetaplugins.zetacore.command.ArgumentList;
import com.zetaplugins.zetacore.command.CommandContext;
import com.zetaplugins.zetacore.command.exception.CommandException;
import com.zetaplugins.zetacore.command.exception.CommandUsageException;
import com.zetaplugins.zetacore.di.annotation.Service;
import com.zetaplugins.zetacore.permission.Permission;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/** CSV files live directly in the plugin folder. The ".csv" extension can be omitted. */
@Service
final class DataSubCommand implements SubCommand {
    private static final String USAGE = "/lifestealz data <import | export> <file>";
    private static final String EXTENSION = ".csv";
    /** Plain file names only, so the command can't reach outside the plugin folder. */
    private static final Pattern FILE_NAME = Pattern.compile("[A-Za-z0-9_-][A-Za-z0-9._-]*");

    private final JavaPlugin plugin;
    private final CommandSupport support;
    private final StorageService storage;
    private final Logger logger;

    DataSubCommand(JavaPlugin plugin, CommandSupport support, StorageService storage, Logger logger) {
        this.plugin = plugin;
        this.support = support;
        this.storage = storage;
        this.logger = logger;
    }

    @Override
    public String name() {
        return "data";
    }

    @Override
    public Permission permission() {
        return Permissions.MANAGE_DATA;
    }

    @Override
    public void execute(CommandContext ctx) throws CommandException {
        ArgumentList args = ctx.getArgs();
        String name = args.getString(2, "");
        if (!FILE_NAME.matcher(name).matches()) throw new CommandUsageException(USAGE);
        if (!name.toLowerCase(Locale.ROOT).endsWith(EXTENSION)) name += EXTENSION;
        Path file = plugin.getDataFolder().toPath().resolve(name);

        switch (args.getString(1, "").toLowerCase(Locale.ROOT)) {
            case "export" -> export(ctx.getSender(), file);
            case "import" -> importFrom(ctx.getSender(), file);
            default -> throw new CommandUsageException(USAGE);
        }
    }

    private void export(CommandSender sender, Path file) {
        support.messages().send(sender, "exportingData", Map.of());
        support.whenDone(sender, storage.players().exportCsv(file), "exportDataError", count ->
                support.messages().send(sender, "exportData", Map.of("%file%", file.getFileName())));
    }

    private void importFrom(CommandSender sender, Path file) {
        support.messages().send(sender, "importingData", Map.of());
        support.whenDone(sender, storage.players().importCsv(file), "importDataError", result -> {
            logger.info("Imported " + result.imported() + " players from " + file.getFileName());
            result.errors().forEach(error -> logger.warning("Skipped " + file.getFileName() + " " + error));
            support.syncEveryoneOnline();
            boolean nothingUsable = result.imported() == 0 && !result.errors().isEmpty();
            support.messages().send(sender, nothingUsable ? "importDataError" : "importData",
                    Map.of("%file%", file.getFileName()));
        });
    }

    @Override
    public List<String> complete(CommandContext ctx) {
        ArgumentList args = ctx.getArgs();
        if (args.size() == 2) return List.of("import", "export");
        if (args.size() == 3 && "import".equalsIgnoreCase(args.getArg(1))) {
            String[] files = plugin.getDataFolder().list((folder, name) -> name.toLowerCase(Locale.ROOT).endsWith(EXTENSION));
            return files == null ? List.of() : List.of(files);
        }
        return List.of();
    }
}
