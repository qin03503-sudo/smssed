import sqlite3
import os
from typing import List
from models import SmsMessage

DB_PATH = os.path.join(os.path.dirname(__file__), "messages.db")


def get_conn():
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    return conn


def init_db():
    conn = get_conn()
    conn.execute("""
        CREATE TABLE IF NOT EXISTS messages (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            sender TEXT NOT NULL,
            phone TEXT NOT NULL,
            body TEXT NOT NULL,
            timestamp INTEGER NOT NULL,
            type TEXT DEFAULT 'inbox',
            received_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        )
    """)
    conn.commit()
    conn.close()


def store_messages(messages: List[SmsMessage]) -> int:
    conn = get_conn()
    count = 0
    for msg in messages:
        conn.execute(
            "INSERT INTO messages (sender, phone, body, timestamp, type) VALUES (?, ?, ?, ?, ?)",
            (msg.sender, msg.phone, msg.body, msg.timestamp, msg.type),
        )
        count += 1
    conn.commit()
    conn.close()
    return count


def get_all_messages() -> List[dict]:
    conn = get_conn()
    rows = conn.execute("SELECT * FROM messages ORDER BY received_at DESC").fetchall()
    conn.close()
    return [dict(r) for r in rows]
