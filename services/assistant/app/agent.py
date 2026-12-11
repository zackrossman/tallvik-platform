"""The tool loop shared by invoice suggestions and chat."""

import json
from typing import Any

import anthropic

from . import config, tools

SYSTEM = """You are the Tallvik bookkeeping assistant. You help small businesses and their
accountants post invoices and answer questions about their books and payroll.
Use the tools to look things up. Keep answers short. Amounts are in the customer's currency."""

_client = anthropic.Anthropic()


def run(messages: list[dict[str, Any]]) -> str:
    for _ in range(config.MAX_TOOL_TURNS):
        response = _client.messages.create(
            model=config.MODEL,
            max_tokens=1024,
            system=SYSTEM,
            tools=tools.TOOL_SPECS,
            messages=messages,
        )
        if response.stop_reason != "tool_use":
            return "".join(block.text for block in response.content if block.type == "text")

        messages.append({"role": "assistant", "content": response.content})
        results = []
        for block in response.content:
            if block.type == "tool_use":
                output = tools.run_tool(block.name, block.input)
                results.append({
                    "type": "tool_result",
                    "tool_use_id": block.id,
                    "content": json.dumps(output, default=str),
                })
        messages.append({"role": "user", "content": results})
    return "I could not finish that. Please try a narrower question."
