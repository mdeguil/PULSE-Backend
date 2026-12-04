"""User store of the mock authentication API, backed by local JSON fixtures.

The simulator never reads an external database (docs/auth-simulator.md):
users come from ``fixtures/users.json`` (HAC-DATA-001 demo users), loaded once
in memory. Each record holds ``user_id``, ``email``, ``password_hash``,
``display_name``, ``role`` and ``account_status``.
"""

import json
from copy import deepcopy
from pathlib import Path

from flask import current_app

DEFAULT_FIXTURES_PATH = Path(__file__).with_name("fixtures") / "users.json"
DEMO_TOKEN_PREFIX = "demo-token-"


def _map_user(row):
    if row is None:
        return None
    return {
        "userId": row["user_id"],
        "email": row["email"],
        "passwordHash": row["password_hash"],
        "displayName": row["display_name"],
        "role": row["role"],
        "accountStatus": row["account_status"],
    }


def load_users(path) -> list[dict]:
    """Read the fixture file; fail fast if it is missing or malformed."""
    with open(path, encoding="utf-8") as handle:
        users = json.load(handle)
    if not isinstance(users, list):
        raise RuntimeError(f"Fixture file {path} must contain a JSON list of users")
    return users


def init_app(app) -> None:
    """Load the user fixtures once at startup."""
    path = app.config.get("USERS_FIXTURES_PATH") or DEFAULT_FIXTURES_PATH
    app.config["USERS"] = load_users(path)


def _users() -> list[dict]:
    return current_app.config["USERS"]


def find_user_by_email(email: str):
    """Look up a user by normalized, lowercase email."""
    wanted = email.strip().lower()
    return _map_user(deepcopy(next(
        (row for row in _users() if row["email"].lower() == wanted), None
    )))


def find_user_by_id(user_id: str):
    return _map_user(deepcopy(next(
        (row for row in _users() if row["user_id"] == user_id), None
    )))


def find_user_by_token(token: str):
    if not token.startswith(DEMO_TOKEN_PREFIX):
        return None
    user_id = token[len(DEMO_TOKEN_PREFIX):]
    if not user_id:
        return None
    return find_user_by_id(user_id)


def demo_token_for_user(user_id: str) -> str:
    return f"{DEMO_TOKEN_PREFIX}{user_id}"
