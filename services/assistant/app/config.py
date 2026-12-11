import os

LEDGER_API = os.environ.get("LEDGER_API", "https://ledger.internal.tallvik.example")
PAYROLL_API = os.environ.get("PAYROLL_API", "https://payroll.tallvik.example/internal")
MAIL_API = os.environ.get("MAIL_API", "https://mail.internal.tallvik.example")
MODEL = os.environ.get("ASSISTANT_MODEL", "claude-sonnet-4-5")
MAX_TOOL_TURNS = 8
SERVICE_TOKEN_PATH = "/var/run/secrets/tallvik/token"
PAYROLL_TOKEN_PATH = "/var/run/secrets/payroll/token"
