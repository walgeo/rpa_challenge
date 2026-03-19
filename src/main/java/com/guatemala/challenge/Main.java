package com.guatemala.challenge;

import com.guatemala.challenge.config.BotConfig;
import com.guatemala.challenge.workflow.UserManagementBot;

public class Main {
    public static void main(String[] args) throws Exception {
        BotConfig config = BotConfig.fromSystemProperties();
        new UserManagementBot(config).run();
    }
}