"""Turns an inbound e-invoice into a posting suggestion."""

from typing import Any

from . import agent


def suggest(customer_id: str, invoice: dict[str, Any]) -> str:
    lines = "\n".join(
        f"- {line['description']}: {line['amount']} (VAT {line['vatCategory']})" for line in invoice.get("lines", [])
    )
    prompt = f"""A new invoice arrived for customer {customer_id}.

Invoice {invoice['invoiceId']} from {invoice['supplierName']} ({invoice.get('supplierContactEmail', '')})
Amount: {invoice['payableAmount']} {invoice['currency']}
Supplier's note: {invoice.get('note', '')}
Lines:
{lines}

Look at how this customer posted earlier invoices from the same supplier, then call
suggest_posting with the account and VAT code. If the invoice is missing something the
customer needs (PO number, delivery reference), reply to the supplier and ask for it."""
    return agent.run([{"role": "user", "content": prompt}])
