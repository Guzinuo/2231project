package com.nexusmind;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.theme.Theme;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication

public class NexusMindApplication implements AppShellConfigurator {
    public static void main(String[] args) {
        SpringApplication.run(NexusMindApplication.class, args);
    }
}
