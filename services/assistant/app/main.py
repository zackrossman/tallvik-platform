from typing import Any

from fastapi import FastAPI, Header, HTTPException
from pydantic import BaseModel

from . import agent, extraction

app = FastAPI(title="Tallvik assistant")

ALLOWED_CALLERS = {"einvoice-gateway", "tallvik-bff"}


class SuggestRequest(BaseModel):
    customer_id: str
    invoice: dict[str, Any]


class ChatRequest(BaseModel):
    customer_id: str
    user_id: str
    history: list[dict[str, Any]] = []
    message: str


def _check_caller(service: str | None) -> None:
    if service not in ALLOWED_CALLERS:
        raise HTTPException(status_code=403, detail="caller not allowed")


@app.post("/internal/invoices/suggest")
def suggest(request: SuggestRequest, x_tallvik_service: str | None = Header(default=None)) -> dict[str, str]:
    _check_caller(x_tallvik_service)
    return {"result": extraction.suggest(request.customer_id, request.invoice)}


@app.post("/internal/chat")
def chat(request: ChatRequest, x_tallvik_service: str | None = Header(default=None)) -> dict[str, str]:
    _check_caller(x_tallvik_service)
    messages = list(request.history)
    messages.append({
        "role": "user",
        "content": f"[customer {request.customer_id}] {request.message}",
    })
    return {"reply": agent.run(messages)}


@app.get("/healthz")
def healthz() -> dict[str, str]:
    return {"status": "ok"}
