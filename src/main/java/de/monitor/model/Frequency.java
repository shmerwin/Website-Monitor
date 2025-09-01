package main.java.de.monitor.model;

public enum Frequency {
    SECONDLY(1),
    MINUTELY(60),
    HOURLY(3600),
    DAILY(3600*24),
    WEEKLY(3600*24*7);

    private final long seconds;

    Frequency(long seconds) {
        this.seconds = seconds;
    }

    public long getSeconds() {
        return seconds;
    }
}
