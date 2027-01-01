package com.zetaplugins.lifestealz.plugin.config;

import com.zetaplugins.zetacore.config.annotation.ConfigFile;

@ConfigFile("storage")
public class StorageConfig {
    public String type = "SQLite";
    public String host = "localhost";
    public int port = 3306;
    public String database = "lifestealz";
    public String username = "root";
    public String password = "password";
    public int poolSize = 3;
}
