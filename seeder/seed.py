"""Seed the pickrr database with fake users and role assignments.

Tables (see src/main/resources/db/migration/V1__init.sql):
  users(id, email UNIQUE, password_hashed, created_at)
  roles(id, name UNIQUE)            -- buyer / seller / admin
  user_roles(user_id, role_id)      -- composite PK

Run the app (or Flyway) first so the schema exists. Then:
  mise run seed -- --users 200
  mise run seed -- --truncate       # wipe seeded data first

Connection settings come from env / .env:
  POSTGRES_HOST (default localhost), POSTGRES_PORT (5432),
  POSTGRES_DB, POSTGRES_USER, POSTGRES_PASSWORD
or, as a fallback, SPRING_DATASOURCE_URL / _USERNAME / _PASSWORD.
"""

import argparse
import os
import random
from datetime import datetime, timedelta, timezone
from pathlib import Path
from urllib.parse import urlparse

import bcrypt
import psycopg
from dotenv import load_dotenv
from faker import Faker

ROOT = Path(__file__).resolve().parents[2]
ROLES = ["buyer", "seller", "admin"]


def parse_args() -> argparse.Namespace:
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("--users", type=int, default=100, help="number of fake users to create (default 100)")
    p.add_argument("--password", default="password", help="plain password for every seeded user (default 'password')")
    p.add_argument("--seed", type=int, default=None, help="random seed for reproducible data")
    p.add_argument("--truncate", action="store_true", help="delete all users and user_roles before seeding")
    return p.parse_args()


def connect() -> psycopg.Connection:
    load_dotenv(ROOT / ".env")

    # Fall back to the Spring-style vars (jdbc:postgresql://host:port/db).
    host, port, db = "localhost", "5432", None
    if url := os.getenv("SPRING_DATASOURCE_URL"):
        parsed = urlparse(url.removeprefix("jdbc:"))
        host, port, db = parsed.hostname or host, str(parsed.port or port), parsed.path.lstrip("/")

    return psycopg.connect(
        host=os.getenv("POSTGRES_HOST", host),
        port=int(os.getenv("POSTGRES_PORT", port)),
        dbname=os.getenv("POSTGRES_DB", db),
        user=os.getenv("POSTGRES_USER") or os.environ["SPRING_DATASOURCE_USERNAME"],
        password=os.getenv("POSTGRES_PASSWORD") or os.environ["SPRING_DATASOURCE_PASSWORD"],
        # DB may be SQL_ASCII, which makes psycopg return text columns as bytes.
        client_encoding="utf8",
    )


def pick_roles() -> list[str]:
    """Most users are buyers; some also sell; a few are admins."""
    r = random.random()
    if r < 0.70:
        return ["buyer"]
    if r < 0.97:
        return ["buyer", "seller"]
    return ["buyer", "seller", "admin"]


def main() -> None:
    args = parse_args()
    if args.seed is not None:
        random.seed(args.seed)
        Faker.seed(args.seed)
    fake = Faker()

    # One hash shared by all seeded users: bcrypt is deliberately slow,
    # hashing per user would make large seeds take minutes. Cost 12 matches V2__seed.sql.
    password_hashed = bcrypt.hashpw(args.password.encode(), bcrypt.gensalt(rounds=12)).decode()

    now = datetime.now(timezone.utc)
    users = [
        (
            fake.unique.email(),
            password_hashed,
            now - timedelta(seconds=random.randint(0, 365 * 24 * 3600)),
        )
        for _ in range(args.users)
    ]

    with connect() as conn, conn.cursor() as cur:
        if args.truncate:
            cur.execute("TRUNCATE user_roles, users RESTART IDENTITY CASCADE")

        cur.executemany(
            "INSERT INTO roles (name) VALUES (%s) ON CONFLICT (name) DO NOTHING",
            [(r,) for r in ROLES],
        )
        cur.execute("SELECT name, id FROM roles")
        role_ids = dict(cur.fetchall())

        user_ids: dict[str, int] = {}
        for email, pw, created_at in users:
            cur.execute(
                """
                INSERT INTO users (email, password_hashed, created_at)
                VALUES (%s, %s, %s)
                ON CONFLICT (email) DO NOTHING
                RETURNING id
                """,
                (email, pw, created_at),
            )
            row = cur.fetchone()
            if row:  # skipped if the email already existed
                user_ids[email] = row[0]

        user_roles = [
            (uid, role_ids[role]) for uid in user_ids.values() for role in pick_roles()
        ]
        cur.executemany(
            "INSERT INTO user_roles (user_id, role_id) VALUES (%s, %s) ON CONFLICT DO NOTHING",
            user_roles,
        )

    print(f"Inserted {len(user_ids)} users and {len(user_roles)} user_roles "
          f"(password for all: {args.password!r})")


if __name__ == "__main__":
    main()
