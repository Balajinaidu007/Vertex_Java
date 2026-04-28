package ext.vertexvis.common.util;

import java.time.Duration;
import java.time.Instant;

public class DurationTimer
{
    Instant startTime;

    public static DurationTimer Get()
    {
        return new DurationTimer();
    }

    public DurationTimer() {
        startTime = Instant.now();
    }

    public DurationTimer(Instant startTime) {
        this.startTime = startTime;
    }

    /**
     * @return the startTime
     */
    public Instant getStartTime()
    {
        return startTime;
    }

    public Duration getDuration()
    {
        return getDuration(Instant.now());
    }

    public Duration getDuration(Instant endTime)
    {
        return Duration.between(startTime, endTime);
    }
}
