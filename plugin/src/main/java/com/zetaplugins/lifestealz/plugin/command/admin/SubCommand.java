package com.zetaplugins.lifestealz.plugin.command.admin;

import com.zetaplugins.zetacore.command.CommandContext;
import com.zetaplugins.zetacore.command.exception.CommandException;
import com.zetaplugins.zetacore.permission.Permission;

import java.util.List;

/**
 * One {@code /lifestealz <name>} command. Argument 0 is always the name itself. The permission is
 * checked before {@link #execute} and {@link #complete} are called.
 */
interface SubCommand {
    String name();

    Permission permission();

    void execute(CommandContext ctx) throws CommandException;

    /** @return options for the last argument; the caller filters them by what is already typed */
    default List<String> complete(CommandContext ctx) {
        return List.of();
    }
}
