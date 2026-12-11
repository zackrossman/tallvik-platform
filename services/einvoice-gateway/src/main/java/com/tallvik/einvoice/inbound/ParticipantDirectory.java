package com.tallvik.einvoice.inbound;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Maps a Peppol participant id (for example 0192:987654321) to a Tallvik customer. */
@Component
public class ParticipantDirectory {

    private final Map<String, String> byParticipant = new ConcurrentHashMap<>();

    public String customerFor(String participantId) {
        return byParticipant.get(participantId);
    }

    public void register(String participantId, String customerId) {
        byParticipant.put(participantId, customerId);
    }
}
