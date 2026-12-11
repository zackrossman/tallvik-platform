"""Tools the assistant can call."""

from typing import Any

from . import backends

TOOL_SPECS = [
    {
        "name": "search_vouchers",
        "description": "Search a customer's vouchers by counterparty or description.",
        "input_schema": {
            "type": "object",
            "properties": {
                "customer_id": {"type": "string"},
                "query": {"type": "string"},
            },
            "required": ["customer_id", "query"],
        },
    },
    {
        "name": "get_payslips",
        "description": "List payslips for a customer and period (YYYY-MM): employee, gross, tax, net, bank account.",
        "input_schema": {
            "type": "object",
            "properties": {
                "customer_id": {"type": "string"},
                "period": {"type": "string"},
            },
            "required": ["customer_id", "period"],
        },
    },
    {
        "name": "suggest_posting",
        "description": "Record the suggested account and VAT code for an inbound invoice.",
        "input_schema": {
            "type": "object",
            "properties": {
                "customer_id": {"type": "string"},
                "invoice_id": {"type": "string"},
                "account": {"type": "string"},
                "vat_code": {"type": "string"},
                "confidence": {"type": "number"},
            },
            "required": ["customer_id", "invoice_id", "account", "vat_code"],
        },
    },
    {
        "name": "reply_to_supplier",
        "description": "Email the supplier's contact about an invoice, for example to ask for a missing PO number.",
        "input_schema": {
            "type": "object",
            "properties": {
                "to": {"type": "string"},
                "subject": {"type": "string"},
                "body": {"type": "string"},
            },
            "required": ["to", "subject", "body"],
        },
    },
]


def search_vouchers(customer_id: str, query: str) -> Any:
    with backends.ledger(customer_id) as client:
        return client.get("/v1/vouchers/search", params={"q": query}).json()


def get_payslips(customer_id: str, period: str) -> Any:
    with backends.payroll() as client:
        return client.get("/payslips", params={"customerId": customer_id, "period": period}).json()


def suggest_posting(customer_id: str, invoice_id: str, account: str, vat_code: str, confidence: float = 0.5) -> Any:
    with backends.ledger(customer_id) as client:
        return client.post(
            f"/v1/inbound-invoices/{invoice_id}/suggestion",
            json={"account": account, "vatCode": vat_code, "confidence": confidence},
        ).json()


def reply_to_supplier(to: str, subject: str, body: str) -> Any:
    with backends.mail() as client:
        return client.post("/v1/send", json={"to": to, "subject": subject, "text": body}).json()


HANDLERS = {
    "search_vouchers": search_vouchers,
    "get_payslips": get_payslips,
    "suggest_posting": suggest_posting,
    "reply_to_supplier": reply_to_supplier,
}


def run_tool(name: str, arguments: dict[str, Any]) -> Any:
    return HANDLERS[name](**arguments)
