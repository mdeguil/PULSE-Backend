"""Fixtures for API tests; users live in memory, no file or network access."""

import pytest

import app as app_module
from security import hash_password


def make_users():
    return [
        {
            "user_id": "usr-20041",
            "email": "ines.moreau@demo.healthaicoach.fr",
            "password_hash": hash_password("TestPassword!"),
            "display_name": "Inès Moreau",
            "role": "USER",
            "account_status": "ACTIVE",
        },
        {
            "user_id": "usr-20043",
            "email": "nadia.haddad@demo.healthaicoach.fr",
            "password_hash": hash_password("TestPassword!"),
            "display_name": "Nadia Haddad",
            "role": "USER",
            "account_status": "DISABLED",
        },
        {
            "user_id": "adm-20001",
            "email": "karim.dupont@demo.healthaicoach.fr",
            "password_hash": hash_password("TestAdmin!"),
            "display_name": "Karim Dupont",
            "role": "FUNCTIONAL_ADMIN",
            "account_status": "ACTIVE",
        },
    ]


@pytest.fixture
def users():
    return make_users()


@pytest.fixture
def client(users):
    app_module.app.config["USERS"] = users
    app_module.service_state["unavailable"] = False
    return app_module.app.test_client()
