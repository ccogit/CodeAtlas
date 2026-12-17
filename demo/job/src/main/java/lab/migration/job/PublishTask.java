package lab.migration.job;

import lab.migration.events.PublishPage;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.stereotype.Component;

@Component
public class PublishTask implements Tasklet {
    private final PublishPage page;
    public PublishTask(PublishPage page) { this.page = page; }
    public RepeatStatus execute(StepContribution contribution, ChunkContext context) {
        return page.send() == 0 ? RepeatStatus.FINISHED : RepeatStatus.CONTINUABLE;
    }
}
