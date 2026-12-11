"""HTTP clients for the services the assistant's tools read from."""

from pathlib import Path

import httpx

from . import config


def _token(path: str) -> str:
    return Path(path).read_text().strip()


def ledger(customer_id: str) -> httpx.Client:
    return httpx.Client(
        base_url=config.LEDGER_API,
        headers={
            "Authorization": f"Bearer {_token(config.SERVICE_TOKEN_PATH)}",
            "X-Tallvik-Service": "assistant",
            "X-Tallvik-Customer": customer_id,
        },
        timeout=15,
    )


def payroll() -> httpx.Client:
    return httpx.Client(
        base_url=config.PAYROLL_API,
        headers={"Authorization": f"Bearer {_token(config.PAYROLL_TOKEN_PATH)}"},
        timeout=15,
    )


def mail() -> httpx.Client:
    return httpx.Client(
        base_url=config.MAIL_API,
        headers={"Authorization": f"Bearer {_token(config.SERVICE_TOKEN_PATH)}"},
        timeout=15,
    )
