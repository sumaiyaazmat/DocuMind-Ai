import requests

OLLAMA_URL = "http://localhost:11434/api/generate"
MODEL_NAME = "llama3.2:3b"

def generate_answer(question, context):

    prompt = f"""
You are DocuMind, a document question-answering assistant.

Answer the user's question using the document context below.

IMPORTANT RULES:
1. Read the entire context carefully.
2. If the context contains information related to the question,
   use that information to answer.
3. Explain the answer in simple and clear language.
4. Do not say information is missing if the context actually
   contains the answer.
5. Never invent facts that are not in the context.
6. Only say "This information is not available in the document"
   when the context truly does not contain the answer.

DOCUMENT CONTEXT:
{context}

USER QUESTION:
{question}

ANSWER:
"""

    payload = {
        "model": MODEL_NAME,
        "prompt": prompt,
        "stream": False,
        "options": {
            "temperature": 0
        }
    }

    try:
        response = requests.post(
            OLLAMA_URL,
            json=payload,
            timeout=180
        )

        response.raise_for_status()

        return response.json()["response"].strip()

    except requests.exceptions.RequestException as error:
        raise Exception(f"Ollama connection error: {error}")
