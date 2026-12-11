package org.delcom.ifs25002springbootmonitoringp3k;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class App {

    private static ConfigurableApplicationContext runningContext;

    public static void main(String[] args) {
        runningContext = start(args);
    }

    static ConfigurableApplicationContext start(String[] args) {
        DotEnv.load();
        return SpringApplication.run(App.class, args);
    }

    static ConfigurableApplicationContext runningContext() {
        return runningContext;
    }
}
