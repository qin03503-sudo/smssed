from pydantic import BaseModel
from typing import List, Optional


class SmsMessage(BaseModel):
    id: int
    sender: str
    phone: str
    body: str
    timestamp: int
    type: str = "inbox"


class SmsBatch(BaseModel):
    messages: List[SmsMessage]


class ApiResponse(BaseModel):
    status: str
    count: int


class PingResponse(BaseModel):
    status: str
