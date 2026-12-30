import secrets

from fastapi import HTTPException


def verify_service_credentials(provided: str | None, expected: str,
                               *, unavailable_message: str):
    if not expected.strip():
        raise HTTPException(status_code=503, detail=unavailable_message)
    if not provided:
        raise HTTPException(status_code=401, detail="Missing service credentials")
    if not secrets.compare_digest(provided.encode("utf-8"), expected.encode("utf-8")):
        raise HTTPException(status_code=403, detail="Invalid service credentials")
