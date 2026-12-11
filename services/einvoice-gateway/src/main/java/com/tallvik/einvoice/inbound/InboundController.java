package com.tallvik.einvoice.inbound;

import com.tallvik.einvoice.forward.AssistantClient;
import com.tallvik.einvoice.forward.LedgerClient;
import java.security.cert.X509Certificate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** AS4 endpoint other Peppol access points deliver to. */
@RestController
public class InboundController {

    private final As4Verifier verifier;
    private final UblInvoiceParser parser;
    private final ParticipantDirectory participants;
    private final AttachmentFetcher attachments;
    private final LedgerClient ledger;
    private final AssistantClient assistant;

    public InboundController(As4Verifier verifier, UblInvoiceParser parser, ParticipantDirectory participants,
            AttachmentFetcher attachments, LedgerClient ledger, AssistantClient assistant) {
        this.verifier = verifier;
        this.parser = parser;
        this.participants = participants;
        this.attachments = attachments;
        this.ledger = ledger;
        this.assistant = assistant;
    }

    @PostMapping("/as4")
    public ResponseEntity<String> receive(
            @RequestAttribute("as4.senderCertificate") X509Certificate senderCertificate,
            @RequestAttribute("as4.signedInfo") byte[] signedInfo,
            @RequestAttribute("as4.signatureValue") byte[] signatureValue,
            @RequestBody byte[] payload) throws Exception {
        verifier.verify(senderCertificate, signedInfo, signatureValue);

        Invoice invoice = parser.parse(payload);
        String customerId = participants.customerFor(invoice.receiverParticipantId());
        if (customerId == null) {
            return ResponseEntity.status(404).body("unknown receiver");
        }

        for (String uri : invoice.attachmentUris()) {
            attachments.fetchAndStore(customerId, invoice.invoiceId(), uri);
        }
        ledger.storeInboundInvoice(customerId, invoice);
        assistant.requestPostingSuggestion(customerId, invoice);
        return ResponseEntity.ok("<Receipt/>");
    }
}
