package com.tallvik.einvoice.inbound;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** Reads a Peppol BIS Billing 3.0 invoice (UBL 2.1). */
@Component
public class UblInvoiceParser {

    private static final String CBC = "urn:oasis:names:specification:ubl:schema:xsd:CommonBasicComponents-2";
    private static final String CAC = "urn:oasis:names:specification:ubl:schema:xsd:CommonAggregateComponents-2";

    public Invoice parse(byte[] xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Document doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml));
        Element root = doc.getDocumentElement();

        List<Invoice.Line> lines = new ArrayList<>();
        NodeList lineNodes = root.getElementsByTagNameNS(CAC, "InvoiceLine");
        for (int i = 0; i < lineNodes.getLength(); i++) {
            Element line = (Element) lineNodes.item(i);
            lines.add(new Invoice.Line(
                    text(line, "Name"),
                    new BigDecimal(text(line, "LineExtensionAmount")),
                    text(line, "ID")));
        }

        List<String> attachments = new ArrayList<>();
        NodeList refs = root.getElementsByTagNameNS(CAC, "ExternalReference");
        for (int i = 0; i < refs.getLength(); i++) {
            attachments.add(text((Element) refs.item(i), "URI"));
        }

        Element supplier = (Element) root.getElementsByTagNameNS(CAC, "AccountingSupplierParty").item(0);
        Element customer = (Element) root.getElementsByTagNameNS(CAC, "AccountingCustomerParty").item(0);
        return new Invoice(
                text(root, "ID"),
                text(customer, "EndpointID"),
                text(supplier, "RegistrationName"),
                text(supplier, "ElectronicMail"),
                new BigDecimal(text(root, "PayableAmount")),
                text(root, "DocumentCurrencyCode"),
                text(root, "Note"),
                lines,
                attachments);
    }

    private static String text(Element parent, String localName) {
        NodeList nodes = parent.getElementsByTagNameNS(CBC, localName);
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().trim();
    }
}
