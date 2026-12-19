"""Centralized structured logging with sensitive field redaction."""

from __future__ import annotations

import logging
import re

_REDACT_PATTERNS = [
    re.compile(r"(Bearer\s+)[A-Za-z0-9\-._~+/]+=*", re.IGNORECASE),
    re.compile(r'("(?:password|token|refresh_token|access_token|api_key|secret)"\s*:\s*")([^"]+)(")', re.IGNORECASE),
]


class RedactingFilter(logging.Filter):
    """Prevents secrets, tokens, or passwords from ever appearing in logs."""

    def filter(self, record: logging.LogRecord) -> bool:
        if isinstance(record.msg, str):
            msg = record.msg
            msg = _REDACT_PATTERNS[0].sub(r"\1[REDACTED]", msg)
            msg = _REDACT_PATTERNS[1].sub(r"\1[REDACTED]\3", msg)
            record.msg = msg
        return True


def configure_logging(debug: bool = False) -> None:
    level = logging.DEBUG if debug else logging.INFO
    root = logging.getLogger()
    if root.handlers:
        root.setLevel(level)
        return

    handler = logging.StreamHandler()
    handler.setFormatter(
        logging.Formatter(
            fmt="%(asctime)s | %(levelname)-7s | %(name)s | %(message)s",
            datefmt="%Y-%m-%dT%H:%M:%S",
        )
    )
    handler.addFilter(RedactingFilter())
    root.setLevel(level)
    root.addHandler(handler)
    # Silence noisy third-party loggers
    logging.getLogger("httpx").setLevel(logging.WARNING)
    logging.getLogger("uvicorn.access").setLevel(logging.INFO)
