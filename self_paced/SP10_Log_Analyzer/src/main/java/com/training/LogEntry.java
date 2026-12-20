package com.training;

import java.time.LocalDateTime;

public record LogEntry(LocalDateTime time, LogLevel level, String service, String message) {
}
