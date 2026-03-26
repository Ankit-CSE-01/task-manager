package com.taskmanager.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Centrally manages application configuration with environment variable overrides.
 */
public class ConfigManager {
    private static final Logger logger = LoggerFactory.getLogger(ConfigManager.class);
    private static final Properties properties = new Properties();

    static {
        try (InputStream input = ConfigManager.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (input == null) {
                logger.warn("Could not find application.properties, using defaults.");
            } else {
                properties.load(input);
                logger.info("Configuration loaded successfully.");
            }
        } catch (IOException ex) {
            logger.error("Error loading configuration: ", ex);
        }
    }

    /**
     * Retrieves a configuration value by key, prioritizing environment variables.
     */
    public static String get(String key, String defaultValue) {
        // Environment variables usually follow uppercase+underscore pattern: APP_DATA_FILE
        String envKey = key.replace('.', '_').toUpperCase();
        String envValue = System.getenv(envKey);
        
        if (envValue != null) return envValue;
        return properties.getProperty(key, defaultValue);
    }

    public static int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(get(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public static boolean getBoolean(String key, boolean defaultValue) {
        return Boolean.parseBoolean(get(key, String.valueOf(defaultValue)));
    }
}
