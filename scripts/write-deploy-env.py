#!/usr/bin/env python3
"""Write Compose interpolation values without exposing them in shell source or logs."""
import json
import os
import sys

NAMES = (
    "DB_USERNAME", "DB_PASSWORD", "JWT_SECRET_KEY",
    "SENS_SMS_ENABLED", "SENS_SERVICE_ID", "NCP_ACCESS_KEY", "NCP_SECRET_KEY", "SENS_SENDER_NUMBER",
    "SMS_ENABLED", "SMS_PROVIDER", "SOLAPI_API_KEY", "SOLAPI_API_SECRET", "SOLAPI_SENDER_NUMBER",
)


def main():
    lines = []
    for name in NAMES:
        value = os.environ.get(name, "")
        if name in ("SENS_SMS_ENABLED", "SMS_ENABLED"):
            value = value or "false"
        if name == "SMS_PROVIDER":
            value = value or "SOLAPI"
        if any(char in value for char in "\r\n\x00"):
            raise SystemExit(f"{name} must be a single-line value")
        # Compose double quotes support escapes; $$ prevents variable interpolation.
        quoted = json.dumps(value, ensure_ascii=False).replace("$", "$$")
        lines.append(f"{name}={quoted}\n")
    fd = os.open(sys.argv[1], os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
    with os.fdopen(fd, "w", encoding="utf-8") as output:
        os.fchmod(output.fileno(), 0o600)
        output.writelines(lines)


if __name__ == "__main__":
    main()
