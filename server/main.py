from fastapi import FastAPI, Depends, HTTPException, Header
from database import init_db, store_messages, get_all_messages
from models import SmsBatch, ApiResponse, PingResponse

app = FastAPI(title="SimApp Mock Server")


def verify_token(authorization: str = Header(None)):
    if not authorization or not authorization.startswith("Bearer "):
        raise HTTPException(status_code=401, detail="unauthorized")
    token = authorization.removeprefix("Bearer ").strip()
    if not token:
        raise HTTPException(status_code=401, detail="unauthorized")


@app.on_event("startup")
async def startup():
    init_db()


@app.get("/api/ping", response_model=PingResponse)
async def ping(auth=Depends(verify_token)):
    return PingResponse(status="ok")


@app.post("/api/sms", response_model=ApiResponse)
async def send_sms(batch: SmsBatch, auth=Depends(verify_token)):
    count = store_messages(batch.messages)
    return ApiResponse(status="ok", count=count)


@app.get("/api/messages")
async def list_messages(auth=Depends(verify_token)):
    return get_all_messages()


if __name__ == "__main__":
    import uvicorn
    uvicorn.run("main:app", host="0.0.0.0", port=8000, reload=True)
