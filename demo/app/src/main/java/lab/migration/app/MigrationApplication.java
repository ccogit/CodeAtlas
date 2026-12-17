package lab.migration.app;

import lab.migration.job.JobRunner;
import lab.migration.job.Reconciliation;
import lab.migration.host.VolumeGenerator;
import java.nio.file.Path;
import lab.migration.events.LocalKafka;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Value;

@SpringBootApplication(scanBasePackages = "lab.migration")
@EntityScan("lab.migration.storage")
@EnableJpaRepositories("lab.migration.storage")
public class MigrationApplication {
    public static void main(String[] args) throws Exception {
        if (args.length == 3 && "--generate".equals(args[0])) {
            new VolumeGenerator().write(Path.of(args[1]), Long.parseLong(args[2]));
            return;
        }
        var context = SpringApplication.run(MigrationApplication.class, args);
        if ("none".equalsIgnoreCase(context.getEnvironment().getProperty("spring.main.web-application-type")))
            context.close();
    }

    @Bean
    ApplicationRunner launch(JobRunner runner, LocalKafka kafka,
                             @Value("${demo.input:}") String file,
                             @Value("${demo.crash:false}") boolean crash) {
        return args -> {
            var result = runner.migrate(file, crash);
            new Reconciliation().verify(result);
            System.out.println(result);
            if (result.published() != kafka.delivered()) throw new IllegalStateException("Event count mismatch");
        };
    }
}
