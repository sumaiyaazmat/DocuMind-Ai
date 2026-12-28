
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, EmailStr
from services.rag_service import generate_answer

import sqlite3
import hashlib
import secrets
import hmac
import re
from pathlib import Path


app = FastAPI(
    title="DocuMind API",
    description="AI-Powered Document Question Answering System",
    version="1.0.0"
)


# ---------------- DATABASE SETUP ----------------

BASE_DIR = Path(__file__).resolve().parent
DB_PATH = BASE_DIR / "documind.db"


def get_connection():
    return sqlite3.connect(DB_PATH)


def create_database():

    conn = get_connection()
    cursor = conn.cursor()

    cursor.execute("""
        CREATE TABLE IF NOT EXISTS users (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            full_name TEXT NOT NULL,
            email TEXT UNIQUE NOT NULL,
            password_hash TEXT NOT NULL,
            salt TEXT NOT NULL,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        )
    """)

    conn.commit()
    conn.close()


create_database()


# ---------------- PASSWORD SECURITY ----------------

def hash_password(password, salt=None):

    if salt is None:
        salt = secrets.token_hex(16)

    password_hash = hashlib.pbkdf2_hmac(
        "sha256",
        password.encode("utf-8"),
        bytes.fromhex(salt),
        200000
    ).hex()

    return password_hash, salt


# ---------------- REQUEST MODELS ----------------

class SignupRequest(BaseModel):
    full_name: str
    email: str
    password: str


class LoginRequest(BaseModel):
    email: str
    password: str


class QuestionRequest(BaseModel):
    question: str
    context: str


# ---------------- HOME ----------------

@app.get("/")
def home():

    return {
        "message": "Welcome to DocuMind API",
        "status": "Backend is running successfully"
    }


@app.get("/health")
def health():

    return {
        "status": "healthy"
    }


# ---------------- SIGNUP ----------------

@app.post("/signup")
def signup(request: SignupRequest):

    full_name = request.full_name.strip()
    email = request.email.strip().lower()
    password = request.password

    if not full_name:
        raise HTTPException(
            status_code=400,
            detail="Name cannot be empty."
        )

    if not re.fullmatch(r"[^@\s]+@[^@\s]+\.[^@\s]+", email):
        raise HTTPException(
            status_code=400,
            detail="Please enter a valid email address."
        )

    if len(password) < 8:
        raise HTTPException(
            status_code=400,
            detail="Password must contain at least 8 characters."
        )

    password_hash, salt = hash_password(password)

    conn = get_connection()
    cursor = conn.cursor()

    try:

        cursor.execute("""
            INSERT INTO users
            (full_name, email, password_hash, salt)
            VALUES (?, ?, ?, ?)
        """, (
            full_name,
            email,
            password_hash,
            salt
        ))

        conn.commit()

        return {
            "success": True,
            "message": "Account created successfully.",
            "user": {
                "id": cursor.lastrowid,
                "full_name": full_name,
                "email": email
            }
        }

    except sqlite3.IntegrityError:

        raise HTTPException(
            status_code=409,
            detail="An account with this email already exists."
        )

    finally:
        conn.close()


# ---------------- LOGIN ----------------

@app.post("/login")
def login(request: LoginRequest):

    email = request.email.strip().lower()
    password = request.password

    conn = get_connection()
    cursor = conn.cursor()

    cursor.execute("""
        SELECT id, full_name, email, password_hash, salt
        FROM users
        WHERE email = ?
    """, (email,))

    user = cursor.fetchone()
    conn.close()

    if user is None:

        raise HTTPException(
            status_code=401,
            detail="Invalid email or password."
        )

    user_id, full_name, user_email, stored_hash, salt = user

    entered_hash, _ = hash_password(password, salt)

    if not hmac.compare_digest(entered_hash, stored_hash):

        raise HTTPException(
            status_code=401,
            detail="Invalid email or password."
        )

    return {
        "success": True,
        "message": "Login successful.",
        "user": {
            "id": user_id,
            "full_name": full_name,
            "email": user_email
        }
    }


# ---------------- DOCUMENT QUESTION ANSWERING ----------------

@app.post("/ask")
def ask_question(request: QuestionRequest):

    if not request.question.strip():

        raise HTTPException(
            status_code=400,
            detail="Question cannot be empty."
        )

    if not request.context.strip():

        raise HTTPException(
            status_code=400,
            detail="Document context cannot be empty."
        )

    try:

        answer = generate_answer(
            request.question,
            request.context
        )

        return {
            "question": request.question,
            "answer": answer,
            "model": "llama3.2:3b"
        }

    except Exception as error:

        raise HTTPException(
            status_code=500,
            detail=str(error)
        )
