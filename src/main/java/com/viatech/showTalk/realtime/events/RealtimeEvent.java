package com.viatech.showTalk.realtime.events;

import java.time.Instant;

public record RealtimeEvent<T>(String type, Long programId, T payload, Instant sentAt) {}