
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from services.rag_service import generate_answer

app = FastAPI(
    title="DocuMind API",
    description="AI-Powered Document Question Answering System",
    version="1.0.0"
)


class QuestionRequest(BaseModel):
    question: str
    context: str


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
