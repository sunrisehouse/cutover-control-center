package com.cutover;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Also scans the packages in cutover.scan-packages (comma separated, e.g. in db.yml),
 * so DefectSource / BatchSource implementations and repositories in other modules are found
 * without renaming this project's package.
 */
@SpringBootApplication(scanBasePackages = {"com.cutover", "com.tptool", "${cutover.scan-packages:com.cutover}"})
@EnableScheduling
public class CutoverApplication {
    public static void main(String[] args) {
        SpringApplication.run(CutoverApplication.class, args);
    }
}
