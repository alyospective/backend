package ru.alyospective.user.service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.springframework.context.annotation.Configuration;
import org.springframework.modulith.events.FailedEventPublications;
import org.springframework.modulith.events.ResubmissionOptions;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import ru.alyospective.user.event.SessionRevocationRequested;

@Configuration
@EnableScheduling
public class SessionRevocationRetry {

    private final FailedEventPublications failedPublications;

    public SessionRevocationRetry(FailedEventPublications failedPublications) {
        this.failedPublications = failedPublications;
    }

    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.MINUTES)
    public void retry() {
        failedPublications.resubmit(
                ResubmissionOptions.defaults()
                        .withMinAge(Duration.ofMinutes(1))
                        .withFilter(
                                publication ->
                                        publication.getEvent()
                                                instanceof SessionRevocationRequested));
    }
}
